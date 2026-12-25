package ir.coffevista.vista_native.features.services.ui.ai

import ir.coffevista.vista_native.features.services.data.ai.VISTA_AI_UPGRADE_URL
import ir.coffevista.vista_native.features.services.data.ai.VistaAiAttachment
import ir.coffevista.vista_native.features.services.data.ai.VistaAiBootstrapData
import ir.coffevista.vista_native.features.services.data.ai.VistaAiChatRequest
import ir.coffevista.vista_native.features.services.data.ai.VistaAiConversationDetail
import ir.coffevista.vista_native.features.services.data.ai.VistaAiConversationSummary
import ir.coffevista.vista_native.features.services.data.ai.VistaAiModelOption
import ir.coffevista.vista_native.features.services.data.ai.VistaAiPlanStatus
import ir.coffevista.vista_native.features.services.data.ai.VistaAiRepository
import ir.coffevista.vista_native.features.services.data.ai.VistaAiStreamEvent
import ir.coffevista.vista_native.features.services.data.ai.VistaAiUsage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VistaAiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeVistaAiRepository(
        private val bootstrapData: VistaAiBootstrapData = VistaAiBootstrapData(
            models = listOf(
                VistaAiModelOption(id = "auto", label = "خودکار", locked = false),
                VistaAiModelOption(id = "pro-1", label = "مدل پیشرفته", locked = true, minRoleLabel = "پرو"),
            ),
            conversations = listOf(
                VistaAiConversationSummary(id = "c1", title = "گفتگوی قبلی"),
            ),
            planStatus = VistaAiPlanStatus(userId = "u1", roleDisplayName = "رایگان"),
            usage = VistaAiUsage(requestsUsed = 2, requestsLimit = 10, exceeded = false, fiveHUsedPct = 20),
        ),
        private val streamHandler: (VistaAiChatRequest) -> Flow<VistaAiStreamEvent> = {
            flow {
                emit(VistaAiStreamEvent.Status("thinking", "در حال تفکر…"))
                emit(VistaAiStreamEvent.Meta("c2", "سوال تستی", "u-msg", "a-msg", "Vista-1", emptyList()))
                emit(VistaAiStreamEvent.Delta("سلام "))
                emit(VistaAiStreamEvent.Delta("ویستا!"))
                emit(VistaAiStreamEvent.Done("c2", "سوال تستی", "a-msg", "سلام ویستا!", "Vista-1", emptyList()))
            }
        },
    ) : VistaAiRepository {
        override suspend fun bootstrap(userId: String) = Result.success(bootstrapData)
        override suspend fun refreshUsageAndPlan(userId: String) =
            Result.success(bootstrapData.planStatus to bootstrapData.usage)

        override suspend fun listConversations(userId: String) = Result.success(bootstrapData.conversations)
        override suspend fun getConversation(userId: String, conversationId: String) = Result.success(
            VistaAiConversationDetail(
                conversation = VistaAiConversationSummary(id = conversationId, title = "گفتگوی قبلی"),
                messages = emptyList(),
            ),
        )

        override suspend fun deleteConversation(userId: String, conversationId: String) = Result.success(Unit)
        override suspend fun sendFeedback(userId: String, messageId: String, rating: String) = Result.success(Unit)
        override suspend fun extractAttachment(
            userId: String,
            filename: String,
            mimeType: String,
            bytes: ByteArray,
        ) = Result.success(VistaAiAttachment(filename = filename, mimeType = mimeType))

        override fun streamChat(userId: String, request: VistaAiChatRequest) = streamHandler(request)
        override fun clearSessionForUser(userId: String?) = Unit
    }

    @Test
    fun bootstrapLoadsModelsAndConversationsAndStreamsChat() = runTest {
        val vm = VistaAiViewModel(FakeVistaAiRepository())
        vm.ensureInitialized("u1")
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.models.size)
        assertEquals("auto", vm.uiState.value.selectedModelId)

        vm.sendMessage("سلام")
        advanceUntilIdle()

        val msgs = vm.uiState.value.messages
        assertEquals(2, msgs.size)
        assertEquals("سلام", msgs[0].content)
        assertEquals("سلام ویستا!", msgs[1].content)
        assertEquals("c2", vm.uiState.value.activeConversationId)
        assertFalse(vm.uiState.value.isStreaming)
    }

    @Test
    fun selectingLockedModelOpensWebsiteUpgradeNotice() = runTest {
        val vm = VistaAiViewModel(FakeVistaAiRepository())
        vm.ensureInitialized("u1")
        advanceUntilIdle()

        val lockedModel = vm.uiState.value.models.first { it.locked }
        vm.selectModel(lockedModel)

        assertEquals("auto", vm.uiState.value.selectedModelId)
        val notice = vm.uiState.value.limitNotice
        assertNotNull(notice)
        assertEquals(VistaAiLimitReason.LockedModel, notice!!.reasonType)
        assertEquals(VISTA_AI_UPGRADE_URL, notice.websiteUrl)
        assertTrue(notice.message.contains("پرو"))
        assertNoStoreSensitiveTerms(notice)

        vm.dismissLimitNotice()
        assertNull(vm.uiState.value.limitNotice)
    }

    @Test
    fun quotaExceededStreamErrorOpensLimitNoticeWithWebsiteUrl() = runTest {
        val repo = FakeVistaAiRepository(
            streamHandler = {
                flow {
                    emit(VistaAiStreamEvent.Error("سهمیه شما تمام شده است", code = "quota_exceeded"))
                }
            },
        )
        val vm = VistaAiViewModel(repo)
        vm.ensureInitialized("u1")
        advanceUntilIdle()

        vm.sendMessage("سوال تست")
        advanceUntilIdle()

        val notice = vm.uiState.value.limitNotice
        assertNotNull(notice)
        assertEquals(VistaAiLimitReason.QuotaExceeded, notice!!.reasonType)
        assertEquals(VISTA_AI_UPGRADE_URL, notice.websiteUrl)
        assertNoStoreSensitiveTerms(notice)
        assertTrue(vm.uiState.value.messages.last().isError)
        assertEquals("quota_exceeded", vm.uiState.value.messages.last().errorCode)
    }

    @Test
    fun openPlanInfoSheetUsesNeutralCopyWithoutSiteTerms() = runTest {
        val activeVm = VistaAiViewModel(FakeVistaAiRepository())
        activeVm.ensureInitialized("u1")
        advanceUntilIdle()

        activeVm.openPlanInfoSheet()
        val infoNotice = activeVm.uiState.value.limitNotice
        assertNotNull(infoNotice)
        assertEquals(VistaAiLimitReason.PlanInfo, infoNotice!!.reasonType)
        assertEquals(VISTA_AI_UPGRADE_URL, infoNotice.websiteUrl)
        assertNoStoreSensitiveTerms(infoNotice)

        val exceededVm = VistaAiViewModel(
            FakeVistaAiRepository(
                bootstrapData = VistaAiBootstrapData(
                    models = listOf(VistaAiModelOption(id = "auto", label = "خودکار", locked = false)),
                    conversations = emptyList(),
                    planStatus = VistaAiPlanStatus(userId = "u1", roleDisplayName = "رایگان"),
                    usage = VistaAiUsage(requestsUsed = 10, requestsLimit = 10, exceeded = true, fiveHUsedPct = 100),
                ),
            ),
        )
        exceededVm.ensureInitialized("u1")
        advanceUntilIdle()

        exceededVm.openPlanInfoSheet()
        val exceededNotice = exceededVm.uiState.value.limitNotice
        assertNotNull(exceededNotice)
        assertEquals(VistaAiLimitReason.QuotaExceeded, exceededNotice!!.reasonType)
        assertEquals(VISTA_AI_UPGRADE_URL, exceededNotice.websiteUrl)
        assertNoStoreSensitiveTerms(exceededNotice)
    }

    private fun assertNoStoreSensitiveTerms(notice: VistaAiLimitNotice) {
        val combined = "${notice.title} ${notice.message}".lowercase()
        assertFalse("Unexpected term سایت in: $combined", combined.contains("سایت"))
        assertFalse("Unexpected term کارمزد in: $combined", combined.contains("کارمزد"))
        assertFalse("Unexpected term فروشگاه in: $combined", combined.contains("فروشگاه"))
        assertFalse("Unexpected term cafevista in: $combined", combined.contains("cafevista"))
    }

    @Test
    fun stopStreamingCancelsActiveStreamCleanly() = runTest {
        val repo = FakeVistaAiRepository(
            streamHandler = {
                flow {
                    emit(VistaAiStreamEvent.Delta("بخشی از پاسخ"))
                    awaitCancellation()
                }
            },
        )
        val vm = VistaAiViewModel(repo)
        vm.ensureInitialized("u1")
        advanceUntilIdle()

        vm.sendMessage("ادامه بده")
        testScheduler.runCurrent()
        assertTrue(vm.uiState.value.isStreaming)

        vm.stopStreaming()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isStreaming)
        assertEquals("بخشی از پاسخ", vm.uiState.value.messages.last().content)
    }

    @Test
    fun accountSwitchIgnoresStaleBootstrapAndConversationResponses() = runTest {
        val u1BootstrapGate = CompletableDeferred<VistaAiBootstrapData>()
        val u1ConversationGate = CompletableDeferred<VistaAiConversationDetail>()
        val u1Data = VistaAiBootstrapData(
            models = listOf(VistaAiModelOption(id = "u1-model", label = "مدل کاربر ۱", locked = false)),
            conversations = listOf(VistaAiConversationSummary(id = "u1-conv", title = "گفتگوی محرمانه ۱")),
            planStatus = VistaAiPlanStatus(userId = "u1", roleDisplayName = "پرو"),
            usage = VistaAiUsage(requestsUsed = 1, requestsLimit = 100, exceeded = false, fiveHUsedPct = 1),
        )
        val u2Data = VistaAiBootstrapData(
            models = listOf(VistaAiModelOption(id = "u2-model", label = "مدل کاربر ۲", locked = false)),
            conversations = listOf(VistaAiConversationSummary(id = "u2-conv", title = "گفتگوی کاربر ۲")),
            planStatus = VistaAiPlanStatus(userId = "u2", roleDisplayName = "رایگان"),
            usage = VistaAiUsage(requestsUsed = 0, requestsLimit = 10, exceeded = false, fiveHUsedPct = 0),
        )

        val repo = object : VistaAiRepository {
            override suspend fun bootstrap(userId: String) = when (userId) {
                "u1" -> Result.success(u1BootstrapGate.await())
                else -> Result.success(u2Data)
            }

            override suspend fun refreshUsageAndPlan(userId: String) = Result.success(null to null)
            override suspend fun listConversations(userId: String) = Result.success(emptyList<VistaAiConversationSummary>())
            override suspend fun getConversation(userId: String, conversationId: String) =
                Result.success(u1ConversationGate.await())

            override suspend fun deleteConversation(userId: String, conversationId: String) = Result.success(Unit)
            override suspend fun sendFeedback(userId: String, messageId: String, rating: String) = Result.success(Unit)
            override suspend fun extractAttachment(userId: String, filename: String, mimeType: String, bytes: ByteArray) =
                Result.success(VistaAiAttachment(filename = filename, mimeType = mimeType))

            override fun streamChat(userId: String, request: VistaAiChatRequest) = flow<VistaAiStreamEvent> {}
            override fun clearSessionForUser(userId: String?) = Unit
        }

        val vm = VistaAiViewModel(repo)
        vm.ensureInitialized("u1")
        testScheduler.runCurrent()

        // Start a conversation fetch for u1 before switching to u2
        vm.openConversation("u1-conv")
        testScheduler.runCurrent()

        // Switch account to u2 before u1 calls finish
        vm.ensureInitialized("u2")
        advanceUntilIdle()

        // Late-arriving u1 responses must NOT overwrite u2 state
        u1BootstrapGate.complete(u1Data)
        u1ConversationGate.complete(
            VistaAiConversationDetail(
                conversation = VistaAiConversationSummary(id = "u1-conv", title = "گفتگوی محرمانه ۱"),
                messages = emptyList(),
            ),
        )
        advanceUntilIdle()

        assertEquals("u2", vm.uiState.value.activeUserId)
        assertEquals(listOf("u2-model"), vm.uiState.value.models.map { it.id })
        assertEquals(listOf("u2-conv"), vm.uiState.value.conversations.map { it.id })
        assertNull(vm.uiState.value.activeConversationId)
        assertEquals("", vm.uiState.value.activeConversationTitle)
    }
}
