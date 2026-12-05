package gr.algominds.proedros.desktop

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import gr.algominds.proedros.ProedrosGame

fun main() {
    val config = Lwjgl3ApplicationConfiguration()
    config.setTitle("Είναι τρελός ο πρόεδρος")
    config.setWindowedMode(1600, 900)
    config.setWindowSizeLimits(1280, 720, -1, -1)
    config.setResizable(true)
    config.useVsync(true)
    config.setForegroundFPS(60)
    config.setBackBufferConfig(8, 8, 8, 8, 16, 0, 4)
    config.setWindowIcon("img/icon128.png", "img/icon32.png", "img/icon16.png")
    Lwjgl3Application(ProedrosGame(desktop = true), config)
}
