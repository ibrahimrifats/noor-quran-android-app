import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

/** One place for the numbers every module shares. */
internal object BuildSettings {
    const val COMPILE_SDK = 37
    const val MIN_SDK = 24
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.library(alias: String) = findLibrary(alias).get()

/**
 * ":core:data" → "com.noor.quran.core.data". Each module gets its own
 * namespace (and R class), derived from its path so it never needs typing.
 */
internal val Project.noorNamespace: String
    get() = "com.noor.quran" + path.replace(':', '.').replace('-', '_')
