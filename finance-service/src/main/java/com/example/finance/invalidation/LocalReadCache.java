package com.example.finance.invalidation;
/** Process-local values to clear after a committed write. */
public interface LocalReadCache { void invalidateLocal(); }
