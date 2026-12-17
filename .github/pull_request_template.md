## Summary

<!-- What changes and why. -->

## Checklist

- [ ] `./gradlew spotlessApply` and `./gradlew build` pass
- [ ] REST contract changed? `api.d.ts` regenerated and `npm run type-check` passes
- [ ] Schema changed? New Flyway migration (postgres and h2) and jOOQ regenerated
- [ ] New solver? Registered in `META-INF/services`, added to `settings.gradle.kts` and `geocoder-app`, with unit tests

## Test plan

<!-- How you verified it. -->
- [ ] `CHANGELOG.md` updated for user-visible changes
- [ ] Docs and UI texts updated in English and Portuguese
