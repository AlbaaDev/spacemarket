import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: {
    // Angular compiles the code in memory, so this disk cache does not see changes and replays old code.
    fsModuleCache: false,
  },
});
