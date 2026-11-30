package fr.clrk.reveil.ui

import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.display.MusicService
import fr.clrk.reveil.display.PickerTab

/** What the picker can ask for. */
interface PickerEvents {
    fun query(text: String)
    fun tab(tab: PickerTab)
    fun source(source: MusicService)
    fun pick(choice: PlaylistChoice)
    fun signIn()
    fun signOut()
    fun close()
}
