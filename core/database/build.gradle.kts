plugins {
    alias(libs.plugins.roam.kmp.library)
    alias(libs.plugins.sqldelight)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.sqldelight.runtime)
            api(libs.sqldelight.coroutines.extensions)
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.sqldelight.android.driver)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        getByName("desktopMain").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
        getByName("desktopTest").dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

/*
 * Schema versioning
 *
 * - `.sq` files under src/commonMain/sqldelight/com/example/roam/core/database are the source of
 *   truth for the current schema and for every generated query.
 * - Each schema change ships a migration `src/commonMain/sqldelight/migrations/<N>.sqm` that
 *   upgrades a version N database to N + 1. `RoamDatabase.Schema.version` is the highest
 *   migration number + 1, so the first migration is `1.sqm` (version 1 -> 2).
 * - After adding a migration, run `./gradlew :core:database:generateCommonMainRoamDatabaseSchema`
 *   and commit the new `databases/<N+1>.db` snapshot. Never edit or delete an existing snapshot
 *   or migration: installed apps depend on them.
 * - `verifyCommonMainRoamDatabaseMigration` (part of `check`) applies the migrations to each
 *   snapshot and fails if the result does not match the `.sq` schema.
 */
sqldelight {
    databases {
        create("RoamDatabase") {
            packageName.set("com.example.roam.core.database")
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
    // NativeSqliteDriver needs the system libsqlite3 linked into the iOS framework.
    linkSqlite.set(true)
}
