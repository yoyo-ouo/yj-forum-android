package top.crazying.forum.core.mvi

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MviViewModelTest {

    private data class TestState(val count: Int = 0) : UiState

    private sealed interface TestIntent : UiIntent {
        data object Increment : TestIntent
    }

    private sealed interface TestEffect : UiEffect {
        data object Ping : TestEffect
    }

    private class TestViewModel : MviViewModel<TestState, TestIntent, TestEffect>(TestState()) {
        override fun onIntent(intent: TestIntent) {
            when (intent) {
                TestIntent.Increment -> {
                    setState { copy(count = count + 1) }
                    emitEffect(TestEffect.Ping)
                }
            }
        }
    }

    @Test
    fun `state updates and effect is emitted`() = runTest {
        val viewModel = TestViewModel()
        val effects = mutableListOf<TestEffect>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effect.collect { effects += it }
        }

        viewModel.onIntent(TestIntent.Increment)
        runCurrent()

        assertEquals(1, viewModel.state.value.count)
        assertEquals(listOf(TestEffect.Ping), effects)
        job.cancel()
    }
}
