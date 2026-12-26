package ir.coffevista.vista_native.features.stories.ui.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCaptureEngineStateTest {

    @Test
    fun `valid full camera lifecycle succeeds`() {
        val sm = CameraCaptureStateMachine()
        assertEquals(CameraEngineState.Closed, sm.state)

        assertTrue(sm.transitionTo(CameraEngineState.Opening))
        assertEquals(CameraEngineState.Opening, sm.state)

        assertTrue(sm.transitionTo(CameraEngineState.Preview))
        assertEquals(CameraEngineState.Preview, sm.state)

        assertTrue(sm.beginRecording("/cache/temp_story.mp4"))
        assertEquals(CameraEngineState.Recording, sm.state)
        assertEquals("/cache/temp_story.mp4", sm.activeRecordingFilePath)

        assertTrue(sm.transitionTo(CameraEngineState.Stopping))
        assertEquals(CameraEngineState.Stopping, sm.state)
        assertEquals("/cache/temp_story.mp4", sm.finishRecording())
        assertNull(sm.activeRecordingFilePath)

        assertTrue(sm.transitionTo(CameraEngineState.Preview))
        assertEquals(CameraEngineState.Preview, sm.state)

        assertTrue(sm.transitionTo(CameraEngineState.Closed))
        assertEquals(CameraEngineState.Closed, sm.state)
    }

    @Test
    fun `illegal transitions are rejected without mutating state`() {
        val sm = CameraCaptureStateMachine()
        assertFalse(sm.transitionTo(CameraEngineState.Recording))
        assertEquals(CameraEngineState.Closed, sm.state)

        assertTrue(sm.transitionTo(CameraEngineState.Opening))
        assertTrue(sm.transitionTo(CameraEngineState.Preview))
        assertFalse(sm.transitionTo(CameraEngineState.Opening))
        assertEquals(CameraEngineState.Preview, sm.state)

        assertTrue(sm.beginRecording("/cache/vid.mp4"))
        assertFalse(sm.transitionTo(CameraEngineState.Preview))
        assertEquals(CameraEngineState.Recording, sm.state)
    }

    @Test
    fun `onStopLifecycle during recording deletes incomplete file and closes`() {
        val sm = CameraCaptureStateMachine(CameraEngineState.Preview)
        assertTrue(sm.beginRecording("/cache/incomplete.mp4"))

        val deletedPaths = mutableListOf<String>()
        val wasRecording = sm.onStopLifecycle { deletedPaths += it }

        assertTrue(wasRecording)
        assertEquals(CameraEngineState.Closed, sm.state)
        assertNull(sm.activeRecordingFilePath)
        assertEquals(listOf("/cache/incomplete.mp4"), deletedPaths)
    }

    @Test
    fun `onStopLifecycle during preview closes cleanly without deleting files`() {
        val sm = CameraCaptureStateMachine(CameraEngineState.Preview)
        val deletedPaths = mutableListOf<String>()

        val wasRecording = sm.onStopLifecycle { deletedPaths += it }

        assertFalse(wasRecording)
        assertEquals(CameraEngineState.Closed, sm.state)
        assertTrue(deletedPaths.isEmpty())
    }
}
