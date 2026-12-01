package com.example.academic.invalidation;
/** Process-local values to clear after a committed write. */
public interface LocalReadCache { void invalidateLocal(); }
