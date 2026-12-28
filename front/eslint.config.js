// @ts-check
const eslint = require("@eslint/js");
const { defineConfig } = require("eslint/config");
const tseslint = require("typescript-eslint");
const angular = require("angular-eslint");

/**
 * Reports every rule as a warning: the code had about 100 errors when ESLint was added, and they are
 * fixed little by little. Once a rule has no warning left, make it an error again.
 */
function asWarnings(configs) {
  const isOn = (level) => level !== "off" && level !== 0;
  const toWarning = (setting) =>
    Array.isArray(setting)
      ? isOn(setting[0]) ? ["warn", ...setting.slice(1)] : setting
      : isOn(setting) ? "warn" : setting;

  return configs.map((config) =>
    config.rules
      ? {
          ...config,
          rules: Object.fromEntries(
            Object.entries(config.rules).map(([rule, setting]) => [rule, toWarning(setting)]),
          ),
        }
      : config,
  );
}

module.exports = asWarnings(defineConfig([
  {
    files: ["**/*.ts"],
    extends: [
      eslint.configs.recommended,
      tseslint.configs.recommended,
      tseslint.configs.stylistic,
      angular.configs.tsRecommended,
    ],
    processor: angular.processInlineTemplates,
    rules: {
      "@angular-eslint/directive-selector": [
        "error",
        {
          type: "attribute",
          prefix: "app",
          style: "camelCase",
        },
      ],
      "@angular-eslint/component-selector": [
        "error",
        {
          type: "element",
          prefix: "app",
          style: "kebab-case",
        },
      ],
    },
  },
  {
    files: ["**/*.html"],
    extends: [
      angular.configs.templateRecommended,
      angular.configs.templateAccessibility,
    ],
    rules: {},
  }
]));
