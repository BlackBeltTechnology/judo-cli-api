package hu.blackbelt.judo.cli.api;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.ResourceSet;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

/**
 * Cache for FQN (Fully Qualified Name) resolution using Guava LoadingCache.
 * <p>
 * This cache provides lazy-loading caching for FQN resolution:
 * <ul>
 *   <li>Forward cache - FQN string to EObject mapping (lazy-loaded on miss)</li>
 *   <li>Reverse cache - EObject to FQN string mapping (lazy-loaded on miss)</li>
 * </ul>
 * <p>
 * Cache hits are O(1). Cache misses iterate through elements until the matching
 * FQN is found, then cache the result. With caching, frequently accessed FQNs
 * become O(1) lookups.
 * <p>
 * Usage:
 * <pre>
 * FqnCache cache = FqnCache.getCache(resourceSet, this::computeFqn);
 * Optional&lt;EObject&gt; obj = cache.resolve("my.fqn.Name");
 * Optional&lt;String&gt; fqn = cache.getFqn(someEObject);
 * </pre>
 */
public class FqnCache {

    private static final long CACHE_EXPIRATION_SECONDS =
            Long.parseLong(System.getProperty("FqnCacheExpiration", "300"));

    // Cache provider: ResourceSet -> FqnCache (one cache per ResourceSet)
    private static final LoadingCache<CacheKey, FqnCache> cacheProvider = CacheBuilder.newBuilder()
            .expireAfterAccess(CACHE_EXPIRATION_SECONDS, TimeUnit.SECONDS)
            .weakKeys()
            .build(new CacheLoader<CacheKey, FqnCache>() {
                @Override
                public FqnCache load(CacheKey key) {
                    return new FqnCache(key.resourceSet, key.fqnComputer);
                }
            });

    // Forward cache: FQN -> EObject (lazy-loaded via LoadingCache)
    private final LoadingCache<String, Optional<EObject>> forwardCache;

    // Reverse cache: EObject -> FQN (lazy-loaded via LoadingCache)
    private final LoadingCache<EObject, Optional<String>> reverseCache;

    // Index for bidirectional lookups (populated as side effect)
    private final Map<String, EObject> forwardIndex = new ConcurrentHashMap<>();

    private final ResourceSet resourceSet;
    private final Function<EObject, Optional<String>> fqnComputer;

    private FqnCache(ResourceSet resourceSet, Function<EObject, Optional<String>> fqnComputer) {
        this.resourceSet = resourceSet;
        this.fqnComputer = fqnComputer;

        // Forward cache: lazily finds element by FQN on cache miss
        this.forwardCache = CacheBuilder.newBuilder()
                .expireAfterAccess(CACHE_EXPIRATION_SECONDS, TimeUnit.SECONDS)
                .build(new CacheLoader<String, Optional<EObject>>() {
                    @Override
                    public Optional<EObject> load(String fqn) {
                        // First check index (populated by reverse lookups)
                        EObject indexed = forwardIndex.get(fqn);
                        if (indexed != null) {
                            return Optional.of(indexed);
                        }
                        // Only scan when this specific FQN is requested and not cached
                        return findElementByFqn(fqn);
                    }
                });

        // Reverse cache: lazily computes FQN for EObject on cache miss
        this.reverseCache = CacheBuilder.newBuilder()
                .weakKeys()
                .expireAfterAccess(CACHE_EXPIRATION_SECONDS, TimeUnit.SECONDS)
                .build(new CacheLoader<EObject, Optional<String>>() {
                    @Override
                    public Optional<String> load(EObject eObject) {
                        Optional<String> fqn = fqnComputer.apply(eObject);
                        // Also populate forward index for bidirectional lookup
                        fqn.ifPresent(f -> forwardIndex.putIfAbsent(f, eObject));
                        return fqn;
                    }
                });
    }

    /**
     * Gets or creates a cache for the given ResourceSet.
     *
     * @param resourceSet the resource set
     * @param fqnComputer function to compute FQN for an EObject
     * @return the cache instance
     */
    public static FqnCache getCache(ResourceSet resourceSet, Function<EObject, Optional<String>> fqnComputer) {
        if (resourceSet == null) {
            throw new IllegalArgumentException("ResourceSet cannot be null");
        }
        try {
            return cacheProvider.get(new CacheKey(resourceSet, fqnComputer));
        } catch (ExecutionException e) {
            throw new RuntimeException("Failed to get FQN cache", e);
        }
    }

    /**
     * Invalidates the cache for the given ResourceSet.
     *
     * @param resourceSet the resource set
     */
    public static void invalidate(ResourceSet resourceSet) {
        if (resourceSet != null) {
            cacheProvider.asMap().keySet().removeIf(key -> key.resourceSet == resourceSet);
        }
    }

    /**
     * Resolves an FQN to an EObject (lazy-loaded on cache miss).
     * <p>
     * Cache hits are O(1). Cache misses iterate through elements until the
     * matching FQN is found, then cache the result.
     *
     * @param fqn the fully qualified name
     * @return an Optional containing the resolved EObject, or empty if not found
     */
    public Optional<EObject> resolve(String fqn) {
        if (fqn == null) {
            return Optional.empty();
        }

        try {
            return forwardCache.get(fqn);
        } catch (ExecutionException e) {
            // Fallback to direct search
            return findElementByFqn(fqn);
        }
    }

    /**
     * Gets the FQN for an EObject (lazy-loaded on cache miss).
     * <p>
     * Cache hits are O(1). Cache misses compute the FQN and cache it.
     *
     * @param eObject the object
     * @return an Optional containing the FQN, or empty if not available
     */
    public Optional<String> getFqn(EObject eObject) {
        if (eObject == null) {
            return Optional.empty();
        }
        try {
            return reverseCache.getUnchecked(eObject);
        } catch (Exception e) {
            return fqnComputer.apply(eObject);
        }
    }

    /**
     * Returns all FQNs currently in the cache.
     * <p>
     * Note: This only returns FQNs that have been resolved/cached so far,
     * not all FQNs in the model.
     *
     * @return stream of cached FQN strings
     */
    public Stream<String> getFqnCollection() {
        return forwardIndex.keySet().stream();
    }

    /**
     * Finds FQNs matching a regex pattern from the cached entries.
     *
     * @param pattern the regex pattern
     * @return stream of matching FQN strings
     */
    public Stream<String> findByPattern(String pattern) {
        if (pattern == null || pattern.isEmpty()) {
            return forwardIndex.keySet().stream();
        }
        return forwardIndex.keySet().stream()
                .filter(fqn -> fqn.matches(pattern));
    }

    /**
     * Clears all cached data.
     */
    public void clear() {
        forwardCache.invalidateAll();
        reverseCache.invalidateAll();
        forwardIndex.clear();
    }

    /**
     * Gets the ResourceSet associated with this cache.
     *
     * @return the resource set
     */
    public ResourceSet getResourceSet() {
        return resourceSet;
    }

    /**
     * Finds an element by FQN by iterating through the ResourceSet.
     * <p>
     * This is O(n) per miss, but with caching, frequently accessed FQNs are O(1).
     *
     * @param fqn the FQN to find
     * @return Optional containing the element, or empty if not found
     */
    private Optional<EObject> findElementByFqn(String fqn) {
        if (resourceSet == null) {
            return Optional.empty();
        }

        // Iterate through elements, computing FQN for each until we find match
        Iterable<Notifier> contents = resourceSet::getAllContents;
        return StreamSupport.stream(contents.spliterator(), false)
                .filter(e -> e instanceof EObject)
                .map(e -> (EObject) e)
                .filter(e -> fqnComputer.apply(e).map(f -> f.equals(fqn)).orElse(false))
                .findFirst();
    }

    /**
     * Cache key combining ResourceSet and fqnComputer identity.
     */
    private static class CacheKey {
        final ResourceSet resourceSet;
        final Function<EObject, Optional<String>> fqnComputer;

        CacheKey(ResourceSet resourceSet, Function<EObject, Optional<String>> fqnComputer) {
            this.resourceSet = resourceSet;
            this.fqnComputer = fqnComputer;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CacheKey)) return false;
            CacheKey cacheKey = (CacheKey) o;
            return resourceSet == cacheKey.resourceSet && fqnComputer == cacheKey.fqnComputer;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(resourceSet) * 31 + System.identityHashCode(fqnComputer);
        }
    }
}