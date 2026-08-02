# Test Project & Report

## Objective
Run the existing tests in the GraphApp project and produce a comprehensive test report.

## Scope

### Backend Tests (Unit - No External Dependencies)
- `AlgorithmContributionServiceImplTest` — Mockito-based service tests
- `AlgorithmExecutionDispatcherTest` — Dispatcher routing tests  
- `GraphGeneratorTest` — Graph model generation tests
- `AlgorithmServiceImplTest` — GraphColoring + LouvainCommunity tests

### Frontend Checks
- `npm run lint` — ESLint with `--max-warnings 0`

### Excluded (Require MySQL/Docker)
- `GraphappApplicationTests` — Requires running MySQL
- `CodeExecutionServiceTest` — Requires Docker + sandbox images

## Execution Steps

1. Run backend unit tests via Maven
2. Run frontend linting
3. Compile results into a Markdown report at `.omo/reports/test-report.md`

## Expected Output
- Test pass/fail counts
- Failure details with stack traces (if any)
- Test infrastructure health assessment
- Recommendations for improvement
