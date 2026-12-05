package top.crazying.forum.core.mvi

/** 页面状态：不可变数据类。 */
interface UiState

/** 用户意图：点击、输入、初始化等。 */
interface UiIntent

/** 一次性副作用：Toast、导航、弹窗等。 */
interface UiEffect
