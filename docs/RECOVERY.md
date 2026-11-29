# Recovery prototype 0.3.0

The estimate uses completed exercise results, not planned workouts. Each set adds a heuristic dose based on repetitions, duration and optional perceived exertion. The contribution decays linearly over 24–48 hours, depending on muscle group. Scores are relative estimates, not physiological measurements. Missing exertion assumes 6/10. Unknown exercise keys are ignored. Recovery sessions are not counted as strength load. Weight is recorded but not yet used for progression.

With recovery enabled, the generator and exercise substitution UI exclude exercises below 60% readiness. The user can explicitly disable this filter or select a recovery session. Some movements have conservative broad area mappings until individually annotated. The algorithm does not account for sleep, outside training, injuries or actual heart-rate recovery.

No database schema migration is required: existing completed set records are read through a join.
