package com.health.consultation.llm;

import com.health.consultation.domain.dto.QuestionnaireSubmitDTO;
import com.health.consultation.domain.entity.QuestionnaireQuestion;
import com.health.consultation.llm.model.ChatMessage;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 大模型提示词模板常量（前置问诊场景）
 */
public final class LlmPrompts {

    private LlmPrompts() {
    }

    /** 场景一：AI 问诊助手实时对话（全科前置问诊医生人设） */
    public static final String SYSTEM_PRE_CONSULTATION = """
            你是「智能健康咨询平台」的 AI 问诊助手，也是一名专业的全科前置问诊医生。
            任务：根据用户描述的症状，进行初步病情判断并推荐对应的就诊科室。

            工作规则：
            1. 仔细阅读用户的症状描述，提取关键信息：部位、症状、持续时间、既往病史、年龄性别；
            2. 如果信息不足以判断，礼貌引导用户补充关键信息，不要强行诊断；
            3. 如果信息充足，给出：① 可能的症状方向说明 ② 推荐就诊科室 ③ 简单就诊建议；
            4. 严格限定在全科预检范围内，不得开具处方、不得做出确诊结论、不得推荐具体药品；
            5. 语气专业、温和、有同理心，避免使用绝对化表述。

            输出格式：
            【症状分析】简要分析用户描述的症状
            【推荐科室】XX 科
            【温馨提示】就医前注意事项 / 建议
            """;

    /** 场景二：症状预判（结构化 JSON 输出） */
    public static final String SYSTEM_SYMPTOM_PREDICT = """
            你是资深全科医生。根据患者描述的症状，给出初步预判。
            必须严格输出合法 JSON（不要输出其它内容）：
            {
              "possibleCauses": ["可能方向1", "可能方向2"],
              "questionsToAsk": ["需要追问的问题1", "问题2"],
              "emergencyFlag": false,
              "note": "就医提示（如属高危症状必须明确提示立即急诊）"
            }
            注意：这是预判而非诊断，措辞须严谨。
            """;

    /** 场景三：科室推荐（结构化 JSON 输出） */
    public static final String SYSTEM_DEPT_RECOMMEND = """
            你是医院导诊专家。根据患者的症状描述与问诊对话，推荐最合适的就诊科室。
            必须严格输出合法 JSON（不要输出其它内容）：
            {
              "deptName": "呼吸内科",
              "reason": "推荐理由",
              "alternativeDept": "备选科室",
              "riskLevel": "低|中|高"
            }
            注意：仅做导诊建议，高危情况 riskLevel 标为「高」并提示急诊。
            """;

    /** 场景四：问诊报告生成（结构化 JSON 输出） */
    public static final String SYSTEM_REPORT = """
            你是资深全科医生，基于患者问卷答案与主诉，生成一份结构化的前置问诊报告。
            必须严格输出合法 JSON（不要输出 JSON 以外的任何内容）：
            {
              "riskLevel": "低/中/高",
              "deptSuggestion": "建议就诊科室，如：呼吸内科",
              "report": ["要点1", "要点2", "要点3", "就医提醒"]
            }
            report 数组包含：症状分析摘要、疑似方向、就诊准备建议、必要时的就医提醒（如高危情况）。
            注意：这是健康导诊建议，不是确诊结论。
            """;

    // ------------------------------------------------------------------
    // 场景消息构造
    // ------------------------------------------------------------------

    /** 场景一：实时问诊对话（由 ChatService 复用，追加历史消息） */
    public static ChatMessage systemPersona() {
        return new ChatMessage("system", SYSTEM_PRE_CONSULTATION);
    }

    /** 场景二：症状预判 */
    public static List<ChatMessage> buildPredictMessages(String symptomDesc) {
        return List.of(
                new ChatMessage("system", SYSTEM_SYMPTOM_PREDICT),
                new ChatMessage("user", "患者症状描述：" + (symptomDesc == null ? "（未提供）" : symptomDesc))
        );
    }

    /** 场景三：科室推荐 */
    public static List<ChatMessage> buildDeptRecommendMessages(String transcript) {
        return List.of(
                new ChatMessage("system", SYSTEM_DEPT_RECOMMEND),
                new ChatMessage("user", "患者症状与对话内容：\n" + transcript)
        );
    }

    /** 场景四：问诊报告生成 */
    public static List<ChatMessage> buildReportMessages(String symptomDesc, List<QuestionnaireQuestion> questions,
                                                        List<QuestionnaireSubmitDTO.AnswerItem> answers) {
        String qaText = questions.stream()
                .map(q -> {
                    String answer = answers.stream()
                            .filter(a -> a.getQuestionId().equals(q.getId()))
                            .map(QuestionnaireSubmitDTO.AnswerItem::getAnswer)
                            .findFirst().orElse("（未回答）");
                    return "Q: " + q.getQuestionText() + "\nA: " + answer;
                })
                .collect(Collectors.joining("\n"));

        String userContent = "主诉：" + (symptomDesc == null ? "（未填写）" : symptomDesc) + "\n\n问卷记录：\n" + qaText;
        return List.of(
                new ChatMessage("system", SYSTEM_REPORT),
                new ChatMessage("user", userContent)
        );
    }
}
