package steps

import io.cucumber.java.Before
import io.cucumber.java.fr.Etantdonné

/** Un monde neuf par scénario, partagé par toutes les classes d’étapes. */
object World {
    lateinit var current: TestWorld
}

class CommonSteps {
    private val world get() = World.current

    @Before
    fun newWorld() {
        World.current = TestWorld()
    }

    @Etantdonné("un administrateur connecté et un randonneur existant")
    fun anAdministratorAndAHiker() {
        world.signInAsAdministrator()
        world.targetHiker = world.aHiker()
    }
}
