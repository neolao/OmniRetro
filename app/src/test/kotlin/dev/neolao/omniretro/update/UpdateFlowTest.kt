package dev.neolao.omniretro.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateFlowTest {
    private val installed = Version(0, 2, 0)
    private val newer = Release(Version(0, 3, 0), "Notes", "https://example.org/a.apk", 200)

    private fun UpdateState.after(vararg events: UpdateEvent): UpdateState =
        events.fold(this) { state, event -> state.on(event) }

    @Test
    fun `a launch check that finds a newer release offers it`() {
        val state =
            UpdateState.Idle.after(
                UpdateEvent.CheckStarted(CheckOrigin.Launch),
                UpdateEvent.CheckFound(newer, installed),
            )
        assertEquals(UpdateState.Available(newer), state)
    }

    @Test
    fun `a launch check that finds nothing stays silent`() {
        val checking = UpdateState.Idle.on(UpdateEvent.CheckStarted(CheckOrigin.Launch))
        assertEquals(UpdateState.Checking(CheckOrigin.Launch), checking)
        assertEquals(UpdateState.Idle, checking.on(UpdateEvent.CheckFound(null, installed)))
    }

    @Test
    fun `a launch check that finds the installed version stays silent`() {
        val same = newer.copy(version = installed)
        val state = UpdateState.Checking(CheckOrigin.Launch).on(UpdateEvent.CheckFound(same, installed))
        assertEquals(UpdateState.Idle, state)
    }

    @Test
    fun `a manual check that finds nothing says up to date`() {
        val state = UpdateState.Checking(CheckOrigin.Manual).on(UpdateEvent.CheckFound(null, installed))
        assertEquals(UpdateState.UpToDate(installed), state)
    }

    @Test
    fun `a manual check that finds an older release says up to date`() {
        val older = newer.copy(version = Version(0, 1, 0))
        val state = UpdateState.Checking(CheckOrigin.Manual).on(UpdateEvent.CheckFound(older, installed))
        assertEquals(UpdateState.UpToDate(installed), state)
    }

    @Test
    fun `a manual check that finds a newer release offers it`() {
        val state = UpdateState.Checking(CheckOrigin.Manual).on(UpdateEvent.CheckFound(newer, installed))
        assertEquals(UpdateState.Available(newer), state)
    }

    @Test
    fun `a failed launch check shows nothing`() {
        assertEquals(UpdateState.Idle, UpdateState.Checking(CheckOrigin.Launch).on(UpdateEvent.CheckFailed))
    }

    @Test
    fun `a failed manual check shows an error`() {
        val state = UpdateState.Checking(CheckOrigin.Manual).on(UpdateEvent.CheckFailed)
        assertEquals(UpdateState.Failed(UpdateFailure.Check, null), state)
    }

    @Test
    fun `a manual start during the launch check turns it into a manual check`() {
        val state = UpdateState.Checking(CheckOrigin.Launch).on(UpdateEvent.CheckStarted(CheckOrigin.Manual))
        assertEquals(UpdateState.Checking(CheckOrigin.Manual), state)
    }

    @Test
    fun `a launch check taken over by a manual one reports up to date`() {
        val state =
            UpdateState.Checking(CheckOrigin.Launch).after(
                UpdateEvent.CheckStarted(CheckOrigin.Manual),
                UpdateEvent.CheckFound(newer.copy(version = installed), installed),
            )
        assertEquals(UpdateState.UpToDate(installed), state)
    }

    @Test
    fun `a launch check taken over by a manual one reports its failure`() {
        val state =
            UpdateState.Checking(CheckOrigin.Launch).after(
                UpdateEvent.CheckStarted(CheckOrigin.Manual),
                UpdateEvent.CheckFailed,
            )
        assertEquals(UpdateState.Failed(UpdateFailure.Check, null), state)
    }

    @Test
    fun `retrying a failed check checks again as a manual check`() {
        val state = UpdateState.Failed(UpdateFailure.Check, null).on(UpdateEvent.Retry)
        assertEquals(UpdateState.Checking(CheckOrigin.Manual), state)
    }

    @Test
    fun `choosing the update starts the download at zero`() {
        assertEquals(UpdateState.Downloading(newer, 0), UpdateState.Available(newer).on(UpdateEvent.UpdateChosen))
    }

    @Test
    fun `progress and completion lead to the installer`() {
        val state =
            UpdateState
                .Available(
                    newer,
                ).after(UpdateEvent.UpdateChosen, UpdateEvent.Progress(50), UpdateEvent.Downloaded)
        assertEquals(UpdateState.Installing(newer), state)
    }

    @Test
    fun `progress is recorded while downloading`() {
        val state = UpdateState.Downloading(newer, 0).on(UpdateEvent.Progress(50))
        assertEquals(UpdateState.Downloading(newer, 50), state)
    }

    @Test
    fun `a failed download shows an error and retry downloads again from zero`() {
        val failed = UpdateState.Downloading(newer, 80).on(UpdateEvent.DownloadFailed)
        assertEquals(UpdateState.Failed(UpdateFailure.Download, newer), failed)
        assertEquals(UpdateState.Downloading(newer, 0), failed.on(UpdateEvent.Retry))
    }

    @Test
    fun `cancelling a download goes idle and ignores late events`() {
        val cancelled = UpdateState.Downloading(newer, 80).on(UpdateEvent.Cancelled)
        assertEquals(UpdateState.Idle, cancelled)
        assertEquals(UpdateState.Idle, cancelled.on(UpdateEvent.Progress(90)))
        assertEquals(UpdateState.Idle, cancelled.on(UpdateEvent.Downloaded))
        assertEquals(UpdateState.Idle, cancelled.on(UpdateEvent.DownloadFailed))
    }

    @Test
    fun `later closes every dialog`() {
        val dialogs =
            listOf(
                UpdateState.Available(newer),
                UpdateState.UpToDate(installed),
                UpdateState.Failed(UpdateFailure.Check, null),
                UpdateState.Failed(UpdateFailure.Download, newer),
                UpdateState.PermissionNeeded(newer),
            )
        for (dialog in dialogs) {
            assertEquals(UpdateState.Idle, dialog.on(UpdateEvent.Dismissed))
        }
    }

    @Test
    fun `a late check result after later is ignored`() {
        val state = UpdateState.Idle.on(UpdateEvent.CheckFound(newer, installed))
        assertEquals(UpdateState.Idle, state)
    }

    @Test
    fun `a blocked install asks for the permission`() {
        assertEquals(UpdateState.PermissionNeeded(newer), UpdateState.Installing(newer).on(UpdateEvent.InstallBlocked))
    }

    @Test
    fun `coming back with the permission resumes the install`() {
        val state = UpdateState.PermissionNeeded(newer).on(UpdateEvent.PermissionChecked(true))
        assertEquals(UpdateState.Installing(newer), state)
    }

    @Test
    fun `coming back without the permission explains again`() {
        val state = UpdateState.PermissionNeeded(newer).on(UpdateEvent.PermissionChecked(false))
        assertEquals(UpdateState.PermissionNeeded(newer), state)
    }

    @Test
    fun `opening the installer ends the flow`() {
        assertEquals(UpdateState.Idle, UpdateState.Installing(newer).on(UpdateEvent.InstallerOpened))
    }

    @Test
    fun `events that do not apply leave the state unchanged`() {
        val downloading = UpdateState.Downloading(newer, 10)
        assertEquals(downloading, downloading.on(UpdateEvent.UpdateChosen))
        assertEquals(downloading, downloading.on(UpdateEvent.Dismissed))
        assertEquals(downloading, downloading.on(UpdateEvent.CheckFailed))
        val available = UpdateState.Available(newer)
        assertEquals(available, available.on(UpdateEvent.Progress(5)))
        assertEquals(available, available.on(UpdateEvent.Retry))
        assertEquals(available, available.on(UpdateEvent.PermissionChecked(true)))
    }

    @Test
    fun `progress fraction follows the release size and stays between 0 and 1`() {
        assertEquals(0.25f, UpdateState.Downloading(newer, 50).fraction, 0.0001f)
        assertEquals(1f, UpdateState.Downloading(newer, 500).fraction, 0f)
        assertEquals(0f, UpdateState.Downloading(newer, -5).fraction, 0f)
        assertTrue(UpdateState.Downloading(newer, 200).fraction == 1f)
    }

    @Test
    fun `a manual check starts again from up to date`() {
        val state = UpdateState.UpToDate(installed).on(UpdateEvent.CheckStarted(CheckOrigin.Manual))
        assertEquals(UpdateState.Checking(CheckOrigin.Manual), state)
    }

    @Test
    fun `a manual check starts again from a failed check`() {
        val failed = UpdateState.Failed(UpdateFailure.Check, null)
        assertEquals(UpdateState.Checking(CheckOrigin.Manual), failed.on(UpdateEvent.CheckStarted(CheckOrigin.Manual)))
    }

    @Test
    fun `a manual check does not replace an offered update or a failed download`() {
        val available = UpdateState.Available(newer)
        assertEquals(available, available.on(UpdateEvent.CheckStarted(CheckOrigin.Manual)))
        val failed = UpdateState.Failed(UpdateFailure.Download, newer)
        assertEquals(failed, failed.on(UpdateEvent.CheckStarted(CheckOrigin.Manual)))
    }

    @Test
    fun `a launch check does not start from up to date`() {
        val upToDate = UpdateState.UpToDate(installed)
        assertEquals(upToDate, upToDate.on(UpdateEvent.CheckStarted(CheckOrigin.Launch)))
    }
}
