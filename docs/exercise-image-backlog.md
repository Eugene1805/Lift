# Exercise Visual Catalog & Asset Backlog

Current state:
- Local seed remains the source of truth for the visible exercise catalog (`159` seeded exercises).
- `159 / 159` seeded exercises now resolve to a key in `ExerciseImageMapper` (`151` distinct keys registered in `ExerciseVectorCatalog` across 10 standalone illustrations and 16 modular biomechanical rigs in `ui/components/exerciseillustration/rigs/`).
- All `97` legacy local `.webp` assets in `res/drawable/` remain mapped and preserved; exercises that have both a stickman vector animation and a raster asset expose both via a swipeable `HorizontalPager` in `ExerciseHeroMedia`.
- Seeded exercises persist a stable `seedKey`, so localized names/instructions update cleanly without mutating database rows.
- Existing installs backfill missing `imagePath` values automatically when `WorkInitializer.SEED_DB_WORK_NAME` advances (currently `"seed_db_work_v15"`).
- `0` local `webp` assets are orphaned in `drawable/`, and `0` seeded exercises lack an illustration (`ExerciseVectorCatalogCompletenessTest` enforces 100% coverage in CI).

## Vector Animation Coverage

- All previously unmapped Batch 1, Batch 2, and Batch 3 exercises (`seed_tricep_extension`, `seed_lunges`, `seed_concentration_curl`, `seed_good_morning`, `seed_rack_pull`, cardio equipment, neck flexion/extension, Smith machine variants, fly/pullover variants, etc.) are covered by minimalist geometric stickman animations rendered on Compose `Canvas`.
- Optional higher-detail raster references for exercises that currently only have a vector animation can still be added to `app/src/main/res/drawable/` at any time; `ExerciseHeroMedia` will automatically enable horizontal swiping (`Animation` / `Reference`) when both exist for the same key.

## Optional Raster Reference Backlog

Exercises that currently show vector-only (no legacy `webp` in `res/drawable/`):
- **Compounds & Machine Variants**: Decline Bench Press (Barbell), Smith Machine Decline Bench, Close Grip Bench, Landmine Press, Paused Squat, Narrow/Wide/High-Foot/Single Leg Press, Smith Machine Row, Seal Row, Underhand Row, Wide Grip Row
- **Isolations & Calisthenics**: Pendulum Squat, Incline/Decline Chest Press (Machine), Lunges, Concentration Curl, Shrugs (Dumbbell), Seated Calf Raise, Standing Calf Raise alias, Tricep Extension (Dumbbell), Tricep Kickback, Reverse Grip Tricep Pushdown, Machine Overhead Triceps Extension, Incline Curl, Zottman Curl, Cable Rear Delt Fly, Low/High/Incline/Decline Cable Fly, Cable Pullover (Rope), Wide/Close/Front Lat Pulldown, Neutral Grip Pull-up, Single Arm Row, Single Arm Overhead Press, Single Leg Curl, Pistol Squat, Side Plank, Sit-up, Decline Sit-up, Neck Curl, Neck Extension
- **Cardio & Conditioning**: Treadmill, Stationary Bike, Elliptical, Stair Climber, Rowing Machine, Burpee, Mountain Climber, Jump Squat

## Naming Rules

- Put optional raster files in `app/src/main/res/drawable/`
- Use lowercase ASCII `snake_case` matching the `seedKeyToDrawable` value in `ExerciseImageMapper`
- Keep legacy aliases only where already persisted in shipped DB data (for example `weigthed_dips`, `dumbell_*`)
- Prefer `webp` for new raster additions; keep transparent or neutral backgrounds with lean file sizes

## Integration Steps (New Exercise or Illustration)

1. Add or reuse a biomechanical rig in `app/src/main/java/com/eugene/lift/ui/components/exerciseillustration/rigs/` and register it in `ExerciseVectorCatalog`
2. Optionally add a matching `webp` asset in `app/src/main/res/drawable/` for swipeable raster reference
3. Map the `seed_*` key (and EN/ES names) in `ExerciseImageMapper` and wire `imagePath = imageFor(context, R.string.seed_...)` in `ExerciseSeeder`
4. Bump `WorkInitializer.SEED_DB_WORK_NAME` when adding or fixing shipped seed paths
5. Run `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug` (including `ExerciseVectorCatalogCompletenessTest`) and visually verify previews
