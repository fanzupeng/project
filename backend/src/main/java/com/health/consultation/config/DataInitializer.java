package com.health.consultation.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.QuestionnaireQuestion;
import com.health.consultation.domain.entity.QuestionnaireTemplate;
import com.health.consultation.domain.entity.SymptomDict;
import com.health.consultation.domain.entity.User;
import com.health.consultation.mapper.DepartmentDictMapper;
import com.health.consultation.mapper.QuestionnaireQuestionMapper;
import com.health.consultation.mapper.QuestionnaireTemplateMapper;
import com.health.consultation.mapper.SymptomDictMapper;
import com.health.consultation.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 首次启动种子数据：
 * 1. 默认管理员账号 admin / 123456
 * 2. 科室字典 + 症状字典（支撑就医导诊）
 * 3. 默认「症状采集」前置问诊问卷模板
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final QuestionnaireTemplateMapper templateMapper;
    private final QuestionnaireQuestionMapper questionMapper;
    private final DepartmentDictMapper departmentDictMapper;
    private final SymptomDictMapper symptomDictMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initAdmin();
        initGuest();
        initDepartments();
        initQuestionnaire();
    }

    private void initGuest() {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "guest"));
        if (count != null && count > 0) {
            return;
        }
        User guest = new User();
        guest.setUsername("guest");
        guest.setPassword(passwordEncoder.encode("guest"));
        guest.setNickname("游客");
        guest.setRole(0);
        guest.setStatus(1);
        userMapper.insert(guest);
        log.info("[DataInitializer] 已创建游客账号 guest");
    }

    private void initAdmin() {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "admin"));
        if (count != null && count > 0) {
            return;
        }
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("123456"));
        admin.setNickname("管理员");
        admin.setRealName("管理员");
        admin.setGender(1);
        admin.setPhone("13800000000");
        admin.setRole(1);
        admin.setStatus(1);
        userMapper.insert(admin);
        log.info("[DataInitializer] 已创建默认管理员 admin/123456，请尽快修改密码");
    }

    private void initDepartments() {
        Long count = departmentDictMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        Map<String, Long> deptIds = new HashMap<>();
        int sort = 1;
        for (String[] row : DEPARTMENTS) {
            DepartmentDict dept = new DepartmentDict();
            dept.setDeptCode(row[0]);
            dept.setDeptName(row[1]);
            dept.setDeptDesc(row[2]);
            dept.setSymptomRange(row[3]);
            dept.setSort(sort++);
            dept.setStatus(1);
            departmentDictMapper.insert(dept);
            deptIds.put(row[1], dept.getId());
        }
        int s = 1;
        for (String[] row : SYMPTOMS) {
            SymptomDict symptom = new SymptomDict();
            symptom.setSymptomCode(row[0]);
            symptom.setSymptomName(row[1]);
            symptom.setCommonCauses(row[2]);
            symptom.setDeptId(deptIds.get(row[3]));
            symptom.setKeyword(row[4]);
            symptom.setSort(s++);
            symptom.setStatus(1);
            symptomDictMapper.insert(symptom);
        }
        log.info("[DataInitializer] 已创建科室字典 {} 条、症状字典 {} 条", DEPARTMENTS.length, SYMPTOMS.length);
    }

    private void initQuestionnaire() {
        Long count = templateMapper.selectCount(
                new LambdaQueryWrapper<QuestionnaireTemplate>().eq(QuestionnaireTemplate::getName, "症状采集问卷"));
        if (count != null && count > 0) {
            return;
        }
        QuestionnaireTemplate template = new QuestionnaireTemplate();
        template.setName("症状采集问卷");
        template.setDescription("首次问诊前的标准化症状采集问卷");
        template.setStatus(1);
        templateMapper.insert(template);
        log.info("[DataInitializer] 已创建问诊问卷模板：{} (id={})", template.getName(), template.getId());

        List<QuestionnaireQuestion> questions = List.of(
                build(template.getId(), "您目前最不适的症状有哪些？（可多选）", "CHECKBOX",
                        "[\"头痛\",\"发热\",\"咳嗽\",\"腹痛\",\"乏力\",\"心悸\",\"其他\"]", 1, 1),
                build(template.getId(), "上述症状持续了多长时间？", "RADIO",
                        "[\"1天以内\",\"1-3天\",\"3-7天\",\"一周以上\"]", 1, 2),
                build(template.getId(), "您的不适程度自评（0 为无感，10 为极度不适）", "SCALE",
                        null, 1, 3),
                build(template.getId(), "您是否有以下既往病史？", "RADIO",
                        "[\"无\",\"高血压\",\"糖尿病\",\"心脏病\",\"其他\"]", 0, 4),
                build(template.getId(), "其它需要补充说明的情况", "TEXTAREA",
                        null, 0, 5)
        );
        questions.forEach(questionMapper::insert);
    }

    private QuestionnaireQuestion build(Long templateId, String text, String type, String options, int required, int sort) {
        QuestionnaireQuestion q = new QuestionnaireQuestion();
        q.setTemplateId(templateId);
        q.setQuestionText(text);
        q.setQuestionType(type);
        q.setOptions(options);
        q.setRequired(required);
        q.setSort(sort);
        return q;
    }

    // -----------------------------------------------------------------
    // 科室字典：[编码, 名称, 描述, 症状范围]
    // -----------------------------------------------------------------
    private static final String[][] DEPARTMENTS = {
            {"GENERAL", "全科医学科", "症状不典型、亚健康、多系统不适时首选", "不明原因不适、乏力、体检解读"},
            {"RESPIRATORY", "呼吸内科", "呼吸道相关症状", "咳嗽、咳痰、发热、咽痛、鼻塞、气促"},
            {"CARDIOLOGY", "心血管内科", "心血管相关症状", "胸痛、心悸、胸闷、气短"},
            {"GASTRO", "消化内科", "消化道相关症状", "腹痛、腹泻、恶心呕吐、反酸、胃胀"},
            {"NEURO", "神经内科", "神经系统相关症状", "头痛、头晕、失眠、肢体麻木"},
            {"ENDOCRINE", "内分泌科", "内分泌代谢相关症状", "多饮多尿、消瘦、乏力、怕热多汗"},
            {"ORTHO", "骨科", "骨骼肌肉系统症状", "腰背痛、关节痛、外伤、颈腰椎不适"},
            {"DERMA", "皮肤科", "皮肤相关症状", "皮疹、瘙痒、荨麻疹、皮炎"},
            {"ENT", "耳鼻喉科", "耳鼻咽喉相关症状", "咽痛、鼻塞、耳鸣、流涕、声音嘶哑"},
            {"OPHTHAL", "眼科", "眼部相关症状", "视物模糊、眼红、眼干、异物感"},
            {"URO", "泌尿外科", "泌尿系统症状", "尿频、尿痛、血尿、排尿困难"},
            {"GEN_SURGERY", "普外科", "外科常见疾病", "腹痛、体表肿块、外伤、胆囊炎"}
    };

    // -----------------------------------------------------------------
    // 症状字典：[编码, 症状名, 常见病因, 关联科室名, 检索关键词]
    // -----------------------------------------------------------------
    private static final String[][] SYMPTOMS = {
            {"SYM_HEADACHE", "头痛", "紧张性头痛、偏头痛、高血压等", "神经内科", "头胀 偏头痛 头昏"},
            {"SYM_DIZZINESS", "头晕", "贫血、低血压、前庭功能紊乱等", "神经内科", "眩晕 头昏 天旋地转"},
            {"SYM_INSOMNIA", "失眠", "精神压力、焦虑、作息紊乱等", "神经内科", "入睡困难 多梦 易醒"},
            {"SYM_NUMBNESS", "手脚麻木", "颈椎病、周围神经病变等", "神经内科", "肢体麻木 针刺感"},
            {"SYM_FEVER", "发热", "感染、炎症、免疫性疾病等", "呼吸内科", "发烧 高热 低热 寒战"},
            {"SYM_COUGH", "咳嗽", "感冒、支气管炎、肺炎等", "呼吸内科", "咳痰 干咳 咳喘 咳血"},
            {"SYM_SORETHROAT", "咽痛", "咽炎、扁桃体炎等", "耳鼻喉科", "喉咙痛 吞咽痛 声音嘶哑"},
            {"SYM_NASAL", "鼻塞流涕", "鼻炎、鼻窦炎、感冒等", "耳鼻喉科", "流涕 打喷嚏 鼻痒"},
            {"SYM_TINNITUS", "耳鸣", "中耳炎、听神经损伤等", "耳鼻喉科", "听力下降 耳朵嗡嗡响"},
            {"SYM_CHEST_PAIN", "胸痛", "心绞痛、肋间神经痛、胸膜炎等", "心血管内科", "心前区痛 绞痛 压榨感"},
            {"SYM_PALPITATION", "心悸", "心律失常、甲亢、焦虑等", "心血管内科", "心慌 心跳快 心动过速"},
            {"SYM_CHEST_TIGHT", "胸闷气短", "心肺疾病、贫血、焦虑等", "心血管内科", "呼吸困难 气促"},
            {"SYM_ABDOMEN", "腹痛", "胃肠炎、胆囊炎、阑尾炎等", "消化内科", "肚子疼 腹胀 绞痛"},
            {"SYM_NAUSEA", "恶心呕吐", "胃肠炎、食物中毒、肝胆疾病等", "消化内科", "反胃 干呕 反酸"},
            {"SYM_DIARRHEA", "腹泻", "肠炎、菌痢、食物不耐受等", "消化内科", "拉肚子 水样便 大便次数多"},
            {"SYM_ACID", "胃胀反酸", "胃食管反流、胃炎等", "消化内科", "嗳气 烧心 胃痛"},
            {"SYM_POLYURIA", "多饮多尿", "糖尿病、尿崩症等", "内分泌科", "多食 消瘦 口渴"},
            {"SYM_FATIGUE", "乏力", "贫血、慢性疲劳、内分泌异常等", "全科医学科", "疲劳 倦怠 没精神"},
            {"SYM_BACK_PAIN", "腰背痛", "腰肌劳损、椎间盘突出、肾结石等", "骨科", "腰痛 背部疼痛 腰酸"},
            {"SYM_JOINT_PAIN", "关节痛", "骨关节炎、类风湿等", "骨科", "膝盖痛 关节肿痛 僵硬"},
            {"SYM_RASH", "皮疹", "过敏、湿疹、荨麻疹、感染等", "皮肤科", "红斑 瘙痒 起疹子"},
            {"SYM_PRURITUS", "皮肤瘙痒", "皮肤干燥、过敏、肝胆疾病等", "皮肤科", "荨麻疹 湿疹 抓痕"},
            {"SYM_BLURRED", "视物模糊", "屈光不正、白内障、眼底病等", "眼科", "视力下降 眼干 眼疲劳"},
            {"SYM_RED_EYE", "眼红", "结膜炎、角膜炎等", "眼科", "结膜充血 眼痛 畏光"},
            {"SYM_DYSURIA", "尿频尿痛", "尿路感染、前列腺炎等", "泌尿外科", "排尿困难 血尿 尿急"}
    };
}
