package com.health.consultation;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.dto.LoginDTO;
import com.health.consultation.domain.entity.ConsultationMessage;
import com.health.consultation.domain.entity.ConsultationSession;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.QuestionnaireQuestion;
import com.health.consultation.domain.entity.QuestionnaireTemplate;
import com.health.consultation.domain.entity.SymptomDict;
import com.health.consultation.domain.entity.User;
import com.health.consultation.domain.enums.MessageRole;
import com.health.consultation.domain.vo.ConsultationReportVO;
import com.health.consultation.domain.vo.LoginVO;
import com.health.consultation.common.redis.RedisCacheUtil;
import com.health.consultation.llm.LlmGateway;
import com.health.consultation.llm.LlmPrompts;
import com.health.consultation.llm.LlmProvider;
import com.health.consultation.llm.support.LlmUsageStats;
import com.health.consultation.service.ConsultationSessionService;
import com.health.consultation.service.DictCacheService;
import com.health.consultation.websocket.ChatSessionManager;
import com.health.consultation.websocket.WsFrame;
import com.health.consultation.mapper.ConsultationSessionMapper;
import com.health.consultation.mapper.DepartmentDictMapper;
import com.health.consultation.mapper.QuestionnaireQuestionMapper;
import com.health.consultation.mapper.QuestionnaireTemplateMapper;
import com.health.consultation.mapper.SymptomDictMapper;
import com.health.consultation.mapper.UserMapper;
import com.health.consultation.service.AuthService;
import com.health.consultation.service.ConsultationMessageService;
import com.health.consultation.service.ConsultationService;
import com.health.consultation.service.SymptomDictService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.socket.WebSocketSession;

import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 应用冒烟测试：上下文装配、种子数据、JWT 登录、会话/消息持久化、字典匹配、分页与归属校验
 */
@SpringBootTest
class ApplicationSmokeTest {

    @Autowired
    private LlmGateway llmGateway;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private QuestionnaireTemplateMapper templateMapper;
    @Autowired
    private QuestionnaireQuestionMapper questionMapper;
    @Autowired
    private ConsultationSessionMapper sessionMapper;
    @Autowired
    private DepartmentDictMapper departmentDictMapper;
    @Autowired
    private SymptomDictMapper symptomDictMapper;
    @Autowired
    private AuthService authService;
    @Autowired
    private ConsultationService consultationService;
    @Autowired
    private ConsultationMessageService messageService;
    @Autowired
    private SymptomDictService symptomDictService;
    @Autowired
    private LlmUsageStats llmUsageStats;
    @Autowired
    private ChatSessionManager sessionManager;
    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    @Autowired
    private DictCacheService dictCacheService;
    @Autowired
    private ConsultationSessionService sessionService;
    @Autowired
    private RedisCacheUtil redisCacheUtil;

    /** 无本地 Redis 环境：用 Mock 替换 StringRedisTemplate，缓存走 spring.cache.type=simple 内存缓存 */
    @MockBean
    private StringRedisTemplate stringRedisTemplate;

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    private User admin() {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "admin"));
    }

    @Test
    void contextLoadsAndDefaultProviderIsDeepSeek() {
        assertNotNull(llmGateway);
        assertEquals(LlmProvider.DEEPSEEK, llmGateway.currentProvider());
    }

    @Test
    void adminSeededAndCanLogin() {
        User admin = admin();
        assertNotNull(admin, "DataInitializer 应创建默认管理员");

        LoginDTO dto = new LoginDTO();
        dto.setUsername("admin");
        dto.setPassword("123456");
        LoginVO vo = authService.login(dto);
        assertNotNull(vo.getToken(), "登录应返回 JWT");
        assertEquals(admin.getId(), vo.getUser().getId());
    }

    @Test
    void guestLoginReturnsToken() {
        LoginVO vo = authService.guestLogin();
        assertNotNull(vo.getToken(), "游客登录应返回 JWT");
        assertEquals("guest", vo.getUser().getUsername());
        assertEquals("游客", vo.getUser().getNickname());
    }

    @Test
    void dictsSeeded() {
        Long deptCount = departmentDictMapper.selectCount(null);
        assertTrue(deptCount != null && deptCount >= 12, "应创建至少 12 个科室");
        Long symptomCount = symptomDictMapper.selectCount(null);
        assertTrue(symptomCount != null && symptomCount >= 25, "应创建至少 25 个症状");
    }

    @Test
    void questionnaireSeededWithFiveQuestions() {
        QuestionnaireTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<QuestionnaireTemplate>()
                        .eq(QuestionnaireTemplate::getStatus, 1)
                        .last("LIMIT 1"));
        assertNotNull(template, "应存在启用的问卷模板");
        Long count = questionMapper.selectCount(
                new LambdaQueryWrapper<QuestionnaireQuestion>()
                        .eq(QuestionnaireQuestion::getTemplateId, template.getId()));
        assertEquals(5, count, "默认问卷应有 5 道题");
    }

    @Test
    void createSessionAndPaginationQueryWork() {
        User admin = admin();
        Long sessionId = consultationService.createSession(admin.getId(), null, "反复咳嗽一周", null);
        assertNotNull(sessionId, "会话 ID 应返回");

        ConsultationSession saved = sessionMapper.selectById(sessionId);
        assertNotNull(saved);
        assertNotNull(saved.getSessionCode(), "会话应有业务编号");
        assertEquals("反复咳嗽一周", saved.getSymptomDesc());

        IPage<ConsultationSession> page = sessionMapper.selectPageByUser(new Page<>(1, 10), admin.getId());
        assertTrue(page.getTotal() >= 1, "会话分页查询应返回记录");
    }

    @Test
    void messagesPersistedAndListed() {
        User admin = admin();
        Long sessionId = consultationService.createSession(admin.getId(), null, "测试会话", null);

        ConsultationMessage userMsg = buildMessage(sessionId, MessageRole.USER, "我这两天咳嗽发烧");
        ConsultationMessage aiMsg = buildMessage(sessionId, MessageRole.AI, "建议留意体温，必要时前往呼吸内科");
        messageService.save(userMsg);
        messageService.save(aiMsg);

        var list = messageService.listBySession(sessionId);
        assertEquals(2, list.size(), "消息应持久化并可按时间正序查询");
        assertEquals("USER", list.get(0).getRole());
    }

    @Test
    void promptScenariosBuildCorrectly() {
        var predict = LlmPrompts.buildPredictMessages("反复咳嗽发热三天");
        assertEquals("system", predict.get(0).getRole());
        assertTrue(predict.get(0).getContent().contains("possibleCauses"), "症状预判模板应要求 JSON 输出");
        assertTrue(predict.get(1).getContent().contains("反复咳嗽发热三天"));

        var dept = LlmPrompts.buildDeptRecommendMessages("我这两天咳嗽发烧");
        assertEquals("system", dept.get(0).getRole());
        assertTrue(dept.get(0).getContent().contains("deptName"), "科室推荐模板应要求 JSON 输出");
    }

    @Test
    void llmUsageStatsRecorded() {
        llmUsageStats.recordAttempt(LlmProvider.DEEPSEEK);
        llmUsageStats.recordResult(LlmProvider.DEEPSEEK, true);
        llmUsageStats.recordTokens(LlmProvider.DEEPSEEK, 123);

        var stats = llmUsageStats.snapshot();
        assertEquals(1, stats.size());
        assertEquals(LlmProvider.DEEPSEEK.name(), stats.get(0).getProvider());
        assertEquals(1, stats.get(0).getTotalCalls());
        assertEquals(1, stats.get(0).getSuccessCalls());
        assertEquals(123, stats.get(0).getTotalTokens());
        assertEquals(100.0, stats.get(0).getSuccessRate(), 0.001);
    }

    @Test
    void dictCacheReadsWithoutError() {
        assertTrue(dictCacheService.getEnabledDepartments().size() >= 12, "科室列表应可读取");
        assertTrue(dictCacheService.getEnabledSymptoms().size() >= 25, "症状列表应可读取");
        // 二次读取命中内存缓存（spring.cache.type=simple）
        assertEquals(dictCacheService.getEnabledDepartments().size(), dictCacheService.getEnabledDepartments().size());
    }

    @Test
    void sessionGetByIdCachedAndEvictedOnUpdate() {
        User admin = admin();
        Long sessionId = consultationService.createSession(admin.getId(), null, "缓存测试", null);

        ConsultationSession s1 = sessionService.getById(sessionId);
        assertNotNull(s1);
        assertEquals(sessionId, s1.getId());

        s1.setDeptName("呼吸内科");
        sessionService.updateById(s1); // 写后失效缓存

        ConsultationSession s2 = sessionService.getById(sessionId);
        assertNotNull(s2);
        assertEquals("呼吸内科", s2.getDeptName());
    }

    @Test
    void rateLimitFailsOpenWithoutRedis() {
        // Redis 不可用时（Mock execute 返回 null）限流放行，保证可用性
        assertTrue(redisCacheUtil.tryAcquire("rl:test:u1", 5, 60));
    }

    @Test
    void sessionManagerTracksMultiSessionIsolation() {
        WebSocketSession s1 = mock(WebSocketSession.class);
        WebSocketSession s2 = mock(WebSocketSession.class);
        sessionManager.add(1L, 100L, s1);
        sessionManager.add(1L, 200L, s2); // 同用户不同会话

        assertEquals(2, sessionManager.onlineCount(), "两个会话应各自独立计数");

        sessionManager.remove(1L, 100L, s1);
        assertEquals(1, sessionManager.onlineCount(), "移除一个会话不影响另一个");
    }

    @Test
    void wsFrameSerializesWithTimestamp() throws Exception {
        WsFrame frame = WsFrame.of("chunk", "内容", 1L);
        String json = objectMapper.writeValueAsString(frame);
        assertTrue(json.contains("\"type\":\"chunk\""));
        assertTrue(json.contains("\"content\":\"内容\""));
        assertTrue(json.contains("\"sessionId\":1"));
        assertTrue(json.contains("\"timestamp\":"), "帧应包含时间戳");
    }

    private ConsultationMessage buildMessage(Long sessionId, MessageRole role, String content) {
        ConsultationMessage m = new ConsultationMessage();
        m.setSessionId(sessionId);
        m.setRole(role.getCode());
        m.setContent(content);
        m.setMsgTime(LocalDateTime.now());
        return m;
    }

    @Test
    void symptomDictMatchesDepartment() {
        DepartmentDict dept = symptomDictService.matchDept("反复咳嗽伴发热三天，还有点头晕");
        assertNotNull(dept, "应能根据症状匹配科室");
        assertTrue(dept.getDeptName().contains("呼吸内科"),
                "咳嗽发热应匹配呼吸内科，实际：" + dept.getDeptName());
    }

    @Test
    void reportOwnershipAndVoMapping() {
        User admin = admin();
        UserContext.set(admin.getId(), admin.getUsername());
        Long sessionId = consultationService.createSession(admin.getId(), null, "腰背痛", null);

        ConsultationReportVO vo = consultationService.getReport(sessionId);
        assertNotNull(vo);
        assertNotNull(vo.getSessionCode());
        assertEquals(sessionId, vo.getId());

        // 结束在线咨询会话：应推荐科室并归档
        ConsultationReportVO finished = consultationService.finishChatSession(sessionId);
        assertEquals(2, finished.getStatus());
        assertTrue(finished.getDeptName() != null && finished.getDeptName().contains("骨科"),
                "腰背痛应推荐骨科，实际：" + finished.getDeptName());
    }
}
