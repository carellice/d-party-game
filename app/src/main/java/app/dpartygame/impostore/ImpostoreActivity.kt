package app.dpartygame.impostore

import android.app.Application
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import kotlin.random.Random

class ImpostoreActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(darkColorScheme()) { ImpostoreApp() } }
    }
}

/** The table as it was last laid: a blank name stands for "Giocatore N". */
data class Setup(
    val names: List<String> = List(4) { "" },
    val impostors: Int = 1,
    val hint: Boolean = true,
    val categories: Set<String> = Words.categories.toSet(),
)

class ImpostoreViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("impostore", Context.MODE_PRIVATE)
    private val used = mutableSetOf<Word>()

    var setup by mutableStateOf(load())
        private set

    /** `null` while setting the table. */
    var round by mutableStateOf<Round?>(null)
        private set

    fun configure(transform: (Setup) -> Setup) {
        val next = transform(setup)
        setup = next.copy(impostors = next.impostors.coerceAtMost(Rules.maxImpostors(next.names.size)))
        prefs.edit {
            putString("names", setup.names.joinToString("\n"))
            putInt("impostors", setup.impostors)
            putBoolean("hint", setup.hint)
            putStringSet("categories", setup.categories)
        }
    }

    /** Deals to the same group again, or to a new one from the setup page. */
    fun deal() {
        val pool = Words.all.filter { it.category in setup.categories }
        if (used.containsAll(pool)) used.removeAll(pool.toSet())
        val players = setup.names.mapIndexed { i, name -> name.trim().ifEmpty { "Giocatore ${i + 1}" } }
        round = Rules.deal(players, setup.impostors, pool - used, Random, round).also { used += it.word }
    }

    fun update(transform: (Round) -> Round) {
        round = round?.let(transform)
    }

    fun quit() {
        round = null
    }

    private fun load(): Setup {
        val defaults = Setup()
        val names = prefs.getString("names", null)?.split("\n")
            ?.takeIf { it.size in Rules.MIN_PLAYERS..Rules.MAX_PLAYERS } ?: defaults.names
        return Setup(
            names = names,
            impostors = prefs.getInt("impostors", 1).coerceIn(1, Rules.maxImpostors(names.size)),
            hint = prefs.getBoolean("hint", true),
            // a category renamed by an update must not leave the pool empty
            categories = prefs.getStringSet("categories", null)?.filter { it in Words.categories }?.toSet()
                ?.ifEmpty { null } ?: defaults.categories,
        )
    }
}
