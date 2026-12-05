package top.crazying.forum.core.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * MVI 基类：单向数据流 [Intent] -> [State] + 一次性 [Effect]。
 *
 * - 状态必顶由 [setState] 以不可变方式更新
 * - 副作用走 Channel，保证只消费一次
 */
abstract class MviViewModel<S : UiState, I : UiIntent, E : UiEffect>(
    initialState: S,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<E>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effect: SharedFlow<E> = _effect.asSharedFlow()

    protected val currentState: S get() = _state.value

    protected fun setState(reduce: S.() -> S) {
        _state.update(reduce)
    }

    protected fun emitEffect(effect: E) {
        _effect.tryEmit(effect)
    }

    abstract fun onIntent(intent: I)
}
