package com.example.teaching.invalidation;
/** Process-local values to clear after a committed write. */
public interface LocalReadCache { void invalidateLocal(); }
