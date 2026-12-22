-- =====================================================================
-- 仁和医院信息管理系统 —— 数据库初始化脚本
-- 数据库：MySQL 8.0    字符集：utf8mb4    存储引擎：InnoDB
-- 用法：mysql -uroot -p123456 < hospital_db.sql   （可一键重复执行）
-- 说明：脚本先删后建，重复导入不会产生重复数据。
-- =====================================================================

DROP DATABASE IF EXISTS hospital_db;
CREATE DATABASE hospital_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE hospital_db;

-- ---------------------------------------------------------------------
-- 1. 科室表：系统的基础字典，被用户、医生、住院记录引用
-- ---------------------------------------------------------------------
CREATE TABLE department (
    id          INT           NOT NULL AUTO_INCREMENT COMMENT '科室主键',
    code        VARCHAR(20)   NOT NULL COMMENT '科室编码，业务唯一标识',
    name        VARCHAR(50)   NOT NULL COMMENT '科室名称',
    location    VARCHAR(100)  DEFAULT NULL COMMENT '科室位置',
    phone       VARCHAR(20)   DEFAULT NULL COMMENT '科室电话',
    description VARCHAR(255)  DEFAULT NULL COMMENT '科室简介',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_code (code),
    UNIQUE KEY uk_dept_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科室表';

-- ---------------------------------------------------------------------
-- 2. 系统用户表：员工账号与患者自助账号统一登录入口
--    role 取值：ADMIN 管理员 / DOCTOR 医生 / NURSE 护士 / PATIENT 患者
--    密码不存明文，存 PBKDF2-HMAC-SHA256 派生值 + 每用户独立随机盐
-- ---------------------------------------------------------------------
CREATE TABLE sys_user (
    id            INT          NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username      VARCHAR(50)  NOT NULL COMMENT '登录名',
    password_hash VARCHAR(128) NOT NULL COMMENT 'PBKDF2 密码哈希（十六进制）',
    salt          VARCHAR(32)  NOT NULL COMMENT '16 字节随机盐（十六进制）',
    real_name     VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    role          VARCHAR(20)  NOT NULL COMMENT '角色：ADMIN/DOCTOR/NURSE/PATIENT',
    dept_id       INT          DEFAULT NULL COMMENT '所属科室',
    phone         VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    email         VARCHAR(100) DEFAULT NULL COMMENT '电子邮箱',
    avatar        VARCHAR(200) DEFAULT NULL COMMENT '头像相对路径',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    last_login    DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    failed_count  INT          NOT NULL DEFAULT 0 COMMENT '当日连续登录失败次数（达到 3 次锁定当日登录）',
    failed_date   DATE         DEFAULT NULL COMMENT '最近一次登录失败日期',
    security_question VARCHAR(100) DEFAULT NULL COMMENT '密保问题（找回密码用）',
    security_answer   VARCHAR(128) DEFAULT NULL COMMENT '密保答案 PBKDF2 哈希',
    security_salt     VARCHAR(32)  DEFAULT NULL COMMENT '密保答案独立盐',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_role (role),
    KEY idx_user_dept (dept_id),
    CONSTRAINT fk_user_dept FOREIGN KEY (dept_id) REFERENCES department (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ---------------------------------------------------------------------
-- 3. 医生档案表：与 sys_user 一对一，保存职称、专长、挂号费等执业信息
-- ---------------------------------------------------------------------
CREATE TABLE doctor (
    id          INT           NOT NULL AUTO_INCREMENT COMMENT '医生主键',
    user_id     INT           NOT NULL COMMENT '关联登录账号',
    dept_id     INT           NOT NULL COMMENT '所属科室',
    title       VARCHAR(30)   NOT NULL COMMENT '职称：主任医师等',
    specialty   VARCHAR(100)  DEFAULT NULL COMMENT '擅长领域',
    intro       VARCHAR(500)  DEFAULT NULL COMMENT '个人简介',
    reg_fee     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '挂号费（元）',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1在岗 0停诊',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_doctor_user (user_id),
    KEY idx_doctor_dept (dept_id),
    CONSTRAINT fk_doctor_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_doctor_dept FOREIGN KEY (dept_id) REFERENCES department (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生档案表';

-- ---------------------------------------------------------------------
-- 4. 患者表：user_id 为空表示现场建档患者，非空表示已注册自助账号
-- ---------------------------------------------------------------------
CREATE TABLE patient (
    id          INT          NOT NULL AUTO_INCREMENT COMMENT '患者主键',
    user_id     INT          DEFAULT NULL COMMENT '关联患者账号，可为空',
    name        VARCHAR(50)  NOT NULL COMMENT '姓名',
    gender      CHAR(1)      NOT NULL DEFAULT '男' COMMENT '性别：男/女',
    birth_date  DATE         DEFAULT NULL COMMENT '出生日期',
    id_card     VARCHAR(18)  NOT NULL COMMENT '身份证号',
    phone       VARCHAR(20)  NOT NULL COMMENT '联系电话',
    address     VARCHAR(200) DEFAULT NULL COMMENT '联系地址',
    blood_type  VARCHAR(10)  DEFAULT NULL COMMENT '血型',
    allergy     VARCHAR(200) DEFAULT NULL COMMENT '过敏史',
    avatar      VARCHAR(200) DEFAULT NULL COMMENT '头像相对路径',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建档时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_patient_id_card (id_card),
    UNIQUE KEY uk_patient_user (user_id),
    KEY idx_patient_name (name),
    KEY idx_patient_phone (phone),
    CONSTRAINT fk_patient_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='患者表';

-- ---------------------------------------------------------------------
-- 5. 挂号预约表：患者 + 医生 + 日期 + 时段，同一患者同一时段不可重复挂号
-- ---------------------------------------------------------------------
CREATE TABLE appointment (
    id           INT           NOT NULL AUTO_INCREMENT COMMENT '挂号主键',
    patient_id   INT           NOT NULL COMMENT '患者',
    doctor_id    INT           NOT NULL COMMENT '医生',
    appoint_date DATE          NOT NULL COMMENT '就诊日期',
    time_slot    VARCHAR(20)   NOT NULL COMMENT '就诊时段：上午/下午',
    symptom      VARCHAR(255)  DEFAULT NULL COMMENT '主诉症状',
    fee          DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '挂号费',
    status       VARCHAR(20)   NOT NULL DEFAULT 'BOOKED' COMMENT '状态：BOOKED已预约/VISITED已就诊/CANCELLED已取消',
    active_slot  TINYINT       GENERATED ALWAYS AS (IF(status = 'CANCELLED', NULL, 1)) VIRTUAL COMMENT '有效挂号标记：取消后为NULL，允许再次挂号',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '挂号时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_appt_patient_slot (patient_id, doctor_id, appoint_date, time_slot, active_slot),
    KEY idx_appt_status_date (status, appoint_date),
    KEY idx_appt_doctor (doctor_id),
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE CASCADE,
    CONSTRAINT fk_appt_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='挂号预约表';

-- ---------------------------------------------------------------------
-- 6. 病历表：一次挂号对应一份病历
-- ---------------------------------------------------------------------
CREATE TABLE medical_record (
    id              INT          NOT NULL AUTO_INCREMENT COMMENT '病历主键',
    appointment_id  INT          NOT NULL COMMENT '对应挂号单',
    patient_id      INT          NOT NULL COMMENT '患者',
    doctor_id       INT          NOT NULL COMMENT '接诊医生',
    chief_complaint VARCHAR(500) DEFAULT NULL COMMENT '主诉',
    diagnosis       VARCHAR(500) NOT NULL COMMENT '诊断结论',
    advice          VARCHAR(500) DEFAULT NULL COMMENT '医嘱',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '就诊时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_record_appointment (appointment_id),
    KEY idx_record_patient (patient_id),
    KEY idx_record_doctor (doctor_id),
    CONSTRAINT fk_record_appt FOREIGN KEY (appointment_id) REFERENCES appointment (id) ON DELETE CASCADE,
    CONSTRAINT fk_record_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE CASCADE,
    CONSTRAINT fk_record_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='病历表';

-- ---------------------------------------------------------------------
-- 7. 药品表：库存与预警线，处方开立时扣减
-- ---------------------------------------------------------------------
CREATE TABLE medicine (
    id          INT           NOT NULL AUTO_INCREMENT COMMENT '药品主键',
    code        VARCHAR(30)   NOT NULL COMMENT '药品编码',
    name        VARCHAR(80)   NOT NULL COMMENT '药品名称',
    spec        VARCHAR(50)   NOT NULL COMMENT '规格',
    unit        VARCHAR(10)   NOT NULL COMMENT '单位',
    price       DECIMAL(10,2) NOT NULL COMMENT '零售单价（元）',
    stock       INT           NOT NULL DEFAULT 0 COMMENT '当前库存',
    warn_stock  INT           NOT NULL DEFAULT 10 COMMENT '库存预警线',
    category    VARCHAR(30)   DEFAULT NULL COMMENT '药品分类',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1在售 0停用',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_medicine_code (code),
    KEY idx_medicine_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品表';

-- ---------------------------------------------------------------------
-- 8. 处方表：一次就诊可开多张处方，总额由明细汇总
-- ---------------------------------------------------------------------
CREATE TABLE prescription (
    id           INT           NOT NULL AUTO_INCREMENT COMMENT '处方主键',
    record_id    INT           NOT NULL COMMENT '所属病历',
    patient_id   INT           NOT NULL COMMENT '患者',
    doctor_id    INT           NOT NULL COMMENT '开方医生',
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '处方总金额',
    status       VARCHAR(20)   NOT NULL DEFAULT 'ISSUED' COMMENT '状态：ISSUED已开立/DISPENSED已发药',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开方时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_pres_record (record_id),
    KEY idx_pres_patient (patient_id),
    CONSTRAINT fk_pres_record FOREIGN KEY (record_id) REFERENCES medical_record (id) ON DELETE CASCADE,
    CONSTRAINT fk_pres_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE CASCADE,
    CONSTRAINT fk_pres_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处方表';

-- ---------------------------------------------------------------------
-- 9. 处方明细表：与处方主表构成主从关系，删除处方级联删除明细
-- ---------------------------------------------------------------------
CREATE TABLE prescription_item (
    id              INT           NOT NULL AUTO_INCREMENT COMMENT '明细主键',
    prescription_id INT           NOT NULL COMMENT '所属处方',
    medicine_id     INT           NOT NULL COMMENT '药品',
    quantity        INT           NOT NULL COMMENT '数量',
    dosage          VARCHAR(100)  DEFAULT NULL COMMENT '用法用量',
    unit_price      DECIMAL(10,2) NOT NULL COMMENT '开方时单价快照',
    amount          DECIMAL(10,2) NOT NULL COMMENT '明细金额 = 单价 × 数量',
    PRIMARY KEY (id),
    KEY idx_item_pres (prescription_id),
    KEY idx_item_medicine (medicine_id),
    CONSTRAINT fk_item_pres FOREIGN KEY (prescription_id) REFERENCES prescription (id) ON DELETE CASCADE,
    CONSTRAINT fk_item_medicine FOREIGN KEY (medicine_id) REFERENCES medicine (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处方明细表';

-- ---------------------------------------------------------------------
-- 10. 住院记录表：登记住院、床位占用、出院结算
-- ---------------------------------------------------------------------
CREATE TABLE admission (
    id            INT           NOT NULL AUTO_INCREMENT COMMENT '住院主键',
    patient_id    INT           NOT NULL COMMENT '患者',
    dept_id       INT           NOT NULL COMMENT '住院科室',
    doctor_id     INT           NOT NULL COMMENT '主管医生',
    bed_no        VARCHAR(20)   NOT NULL COMMENT '床位号',
    diagnosis     VARCHAR(200)  DEFAULT NULL COMMENT '入院诊断',
    admit_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入院时间',
    discharge_time DATETIME     DEFAULT NULL COMMENT '出院时间',
    deposit       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '预交押金',
    status        VARCHAR(20)   NOT NULL DEFAULT 'IN_HOSPITAL' COMMENT '状态：IN_HOSPITAL在院/DISCHARGED已出院',
    active_patient_id INT GENERATED ALWAYS AS (IF(status = 'IN_HOSPITAL', patient_id, NULL)) VIRTUAL COMMENT '在院患者唯一标记，出院后为 NULL',
    active_bed_no VARCHAR(20) GENERATED ALWAYS AS (IF(status = 'IN_HOSPITAL', bed_no, NULL)) VIRTUAL COMMENT '占用床位唯一标记，出院后为 NULL',
    PRIMARY KEY (id),
    UNIQUE KEY uk_adm_active_patient (active_patient_id),
    UNIQUE KEY uk_adm_active_bed (active_bed_no),
    KEY idx_adm_patient (patient_id),
    KEY idx_adm_status (status),
    KEY idx_adm_dept (dept_id),
    CONSTRAINT fk_adm_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE CASCADE,
    CONSTRAINT fk_adm_dept FOREIGN KEY (dept_id) REFERENCES department (id),
    CONSTRAINT fk_adm_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='住院记录表';

-- ---------------------------------------------------------------------
-- 11. 收费单表：挂号、处方、住院押金统一走收费单，便于统一结算
-- ---------------------------------------------------------------------
CREATE TABLE bill (
    id          INT           NOT NULL AUTO_INCREMENT COMMENT '收费单主键',
    bill_no     VARCHAR(32)   NOT NULL COMMENT '收费单号',
    patient_id  INT           NOT NULL COMMENT '患者',
    biz_type    VARCHAR(20)   NOT NULL COMMENT '业务类型：REG挂号/PRESCRIPTION处方/ADMISSION住院',
    biz_id      INT           NOT NULL COMMENT '业务单据主键',
    amount      DECIMAL(10,2) NOT NULL COMMENT '金额（元）',
    pay_method  VARCHAR(20)   DEFAULT NULL COMMENT '支付方式：CASH/ALIPAY/WECHAT/CARD',
    status      VARCHAR(20)   NOT NULL DEFAULT 'UNPAID' COMMENT '状态：UNPAID待缴费/PAID已缴费/REFUNDED已退费/CANCELLED已作废',
    operator_id INT           DEFAULT NULL COMMENT '收费员',
    pay_time    DATETIME      DEFAULT NULL COMMENT '缴费时间',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开单时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bill_no (bill_no),
    KEY idx_bill_patient (patient_id),
    KEY idx_bill_status (status),
    KEY idx_bill_biz (biz_type, biz_id),
    CONSTRAINT fk_bill_patient FOREIGN KEY (patient_id) REFERENCES patient (id) ON DELETE CASCADE,
    CONSTRAINT fk_bill_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收费单表';

-- ---------------------------------------------------------------------
-- 12. 附件表：患者头像、病历影像等上传文件的元数据
-- ---------------------------------------------------------------------
CREATE TABLE attachment (
    id            INT          NOT NULL AUTO_INCREMENT COMMENT '附件主键',
    biz_type      VARCHAR(20)  NOT NULL COMMENT '业务类型：PATIENT患者/RECORD病历',
    biz_id        INT          NOT NULL COMMENT '业务主键',
    original_name VARCHAR(200) NOT NULL COMMENT '原始文件名',
    stored_name   VARCHAR(200) NOT NULL COMMENT '重命名后的存储文件名',
    file_path     VARCHAR(300) NOT NULL COMMENT '相对存储目录',
    file_size     BIGINT       NOT NULL COMMENT '文件大小（字节）',
    content_type  VARCHAR(100) DEFAULT NULL COMMENT 'MIME 类型',
    uploader_id   INT          DEFAULT NULL COMMENT '上传人',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (id),
    KEY idx_att_biz (biz_type, biz_id),
    CONSTRAINT fk_att_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件表';

-- =====================================================================
-- 初始化数据
-- 所有演示账号初始密码均为 123456（数据库中以加盐哈希形式存储）
-- =====================================================================
INSERT INTO department (id, code, name, location, phone, description, status) VALUES
(1, 'NEIKE', '内科',   '门诊楼 2 层', '010-88001001', '心血管、呼吸、消化系统内科诊疗', 1),
(2, 'WAIKE', '外科',   '门诊楼 3 层', '010-88001002', '普外、骨科、创伤外科诊疗', 1),
(3, 'ERKE',  '儿科',   '门诊楼 1 层', '010-88001003', '儿童常见病、多发病诊疗', 1),
(4, 'FCK',   '妇产科', '住院楼 4 层', '010-88001004', '妇科、产科诊疗与围产保健', 1),
(5, 'JZK',   '急诊科', '急诊楼 1 层', '010-88001005', '24 小时急诊急救', 1),
(6, 'YJK',   '药剂科', '门诊楼 1 层', '010-88001006', '门诊药房与药品管理', 1);

INSERT INTO sys_user (id, username, password_hash, salt, real_name, role, dept_id, phone, email, status,
                      security_question, security_answer, security_salt) VALUES
(1, 'admin', '6a8139b5572cb5fcc37f033750b50fd4802304c903b11c507b0bc620d7b4584c', '56ba28aab0a28fd627bf1b4703ac465e', '系统管理员', 'ADMIN',   NULL, '13800000001', 'admin@renhe.com',    1,
 '您的出生地是？', 'ca701b0b26561c43e08a3563d2a4b03129f8dfd4a136213cd78f8c65ada74140', 'a4369c803575c1272d569ad16e05de3b'),
(2, 'zhangwei', '620de02c101bb143dc74c0f6b9bacf1af593ca9c1dc18f6080c06cc7116ea984', '0cbac9af9a7ae793ee5064a1e86811e9', '张伟', 'DOCTOR',  1, '13800000002', 'zhangwei@renhe.com', 1,
 '您的出生地是？', '7a00bd85a28a9f62eaf180c41e5cdbf5b37f837fa6251de18dcabb878488fdc8', 'b53611b13732de7f20267c8df68866e2'),
(3, 'lina', '9a2e21fe8a054cbcf4828483abb43812fac97a0d45551c3afb437d956349df6e', 'c2d758dcd0050bc3010b5627d0e9f137', '李娜', 'DOCTOR',  2, '13800000003', 'lina@renhe.com',     1,
 '您的出生地是？', '94b9261d0f4faf7c21cab1aa7ddaa60878295cd38dc952eb6f4358a398f75005', '3246b22e518ac6589af95e5450cd7b49'),
(4, 'wangfang', '6513a903f440dbfc6b684156f12f10ec296669c95c5fdeaab19b42eaebe6cf49', '39e0a6ba07a7aff5be1b909893c9a068', '王芳', 'NURSE',   1, '13800000004', 'wangfang@renhe.com', 1,
 '您的出生地是？', '1c38fe38bd3cef941dd43438b0fcd39c6ad739f2db2a5db3985bf56e3e675290', '7783b8192c1ceeef721333a013a13ddd'),
(5, 'patient01', 'f07029dfbe51d3e89ef7a830b0e90ae80108ea288a03fc9df45d70c4428b3bd8', '72f31ba49781117e6db44956d9111214', '陈晨', 'PATIENT', NULL, '13900000001', 'patient01@renhe.com', 1,
 '您的出生地是？', 'e368e772bc033fabdf2d8a6bc1f820eff9ccba79f44e74ccb53292606d0db793', 'd4bd22deb9b7dcd515ae6aa96ec9acf7'),
(6, 'patient02', '8a97f352f60a5bb8ad5e1f08ef26ed86dd11d03640da06f0028fbbe570c3ad49', '3322ba1b5aff0bc591eda0b9a8b98f9b', '刘洋', 'PATIENT', NULL, '13900000002', 'patient02@renhe.com', 1,
 '您的出生地是？', '38cd58f8b90e513fae61d220eee30e8df582a1e57b47bf315a046b8b03052b04', '9f307485f3db07df3eb36e27679086a9');

INSERT INTO doctor (id, user_id, dept_id, title, specialty, intro, reg_fee, status) VALUES
(1, 2, 1, '主任医师', '冠心病、高血压、心律失常', '从事心血管内科临床工作 25 年，擅长复杂心律失常的介入治疗。', 30.00, 1),
(2, 3, 2, '副主任医师', '腹腔镜微创手术、甲状腺疾病', '普外科副主任医师，累计完成微创手术 3000 余例。', 20.00, 1);

INSERT INTO patient (id, user_id, name, gender, birth_date, id_card, phone, address, blood_type, allergy) VALUES
(1, 5, '陈晨', '男', '1992-03-18', '110101199203180012', '13900000001', '北京市朝阳区建国路 88 号', 'A', '青霉素过敏'),
(2, 6, '刘洋', '女', '1988-11-02', '110101198811020026', '13900000002', '北京市海淀区中关村大街 1 号', 'B', '无'),
(3, NULL, '王小明', '男', '2015-06-09', '110101201506090030', '13700000003', '北京市西城区金融街 5 号', 'O', '头孢过敏'),
(4, NULL, '赵桂兰', '女', '1951-01-25', '110101195101250042', '13700000004', '北京市丰台区丰台路 22 号', 'AB', '无');

INSERT INTO medicine (id, code, name, spec, unit, price, stock, warn_stock, category, status) VALUES
(1, 'M0001', '阿莫西林胶囊',   '0.25g*24 粒', '盒', 18.50, 320, 50, '抗生素', 1),
(2, 'M0002', '布洛芬缓释胶囊', '0.3g*20 粒',  '盒', 22.00, 180, 40, '解热镇痛', 1),
(3, 'M0003', '阿托伐他汀钙片', '20mg*7 片',   '盒', 46.80,  12, 30, '心血管', 1),
(4, 'M0004', '复方甘草片',     '100 片/瓶',   '瓶',  9.90, 260, 60, '呼吸系统', 1),
(5, 'M0005', '0.9% 氯化钠注射液', '500ml',    '袋',  5.60, 500, 100, '输液', 1),
(6, 'M0006', '头孢克肟颗粒',   '50mg*6 袋',   '盒', 32.00,  8, 20, '抗生素', 1),
(7, 'M0007', '蒙脱石散',       '3g*10 袋',    '盒', 19.80, 150, 30, '消化系统', 1),
(8, 'M0008', '硝苯地平控释片', '30mg*7 片',   '盒', 38.50,  95, 25, '心血管', 1);

INSERT INTO appointment (id, patient_id, doctor_id, appoint_date, time_slot, symptom, fee, status, create_time) VALUES
(1,  1, 1, '2026-12-07', '上午', '反复胸闷两周，活动后加重',       30.00, 'VISITED',   '2026-12-06 09:12:00'),
(2,  2, 2, '2026-12-14', '上午', '颈部发现肿物一月余',             20.00, 'BOOKED',    '2026-12-13 16:40:00'),
(3,  3, 1, '2026-12-14', '下午', '发热伴咳嗽三天',                 30.00, 'BOOKED',    '2026-12-14 08:15:00'),
(4,  4, 2, '2026-12-10', '上午', '右膝关节疼痛半年',               20.00, 'VISITED',   '2026-12-09 10:05:00'),
(5,  1, 1, '2026-12-08', '上午', '心慌、乏力一周，要求复查',       30.00, 'CANCELLED', '2026-12-07 15:20:00'),
(6,  2, 1, '2026-12-09', '下午', '咳嗽咳痰五天，夜间明显',         30.00, 'VISITED',   '2026-12-09 08:30:00'),
(7,  3, 2, '2026-12-11', '上午', '咽痛伴发热两天',                 20.00, 'VISITED',   '2026-12-10 09:00:00'),
(8,  4, 1, '2026-12-12', '上午', '血压控制不佳，头晕',             30.00, 'VISITED',   '2026-12-11 14:12:00'),
(9,  1, 2, '2026-12-13', '下午', '胃部隐痛、反酸两周',             20.00, 'VISITED',   '2026-12-12 17:05:00'),
(10, 2, 1, '2026-12-14', '上午', '口渴多饮、血糖偏高复诊',         30.00, 'VISITED',   '2026-12-14 07:50:00'),
(11, 3, 1, '2026-12-15', '上午', '胸闷复查',                       30.00, 'BOOKED',    '2026-12-14 09:20:00'),
(12, 4, 2, '2026-12-16', '下午', '膝关节复查',                     20.00, 'BOOKED',    '2026-12-14 09:35:00');

INSERT INTO medical_record (id, appointment_id, patient_id, doctor_id, chief_complaint, diagnosis, advice, create_time) VALUES
(1, 1,  1, 1, '反复胸闷两周，活动后加重',           '冠状动脉粥样硬化性心脏病 稳定型心绞痛', '低盐低脂饮食，规律服药，两周后复查心电图', '2026-12-07 09:30:00'),
(2, 4,  4, 2, '右膝关节疼痛半年，上下楼加重',       '右膝骨关节炎',                          '减少负重活动，局部理疗，必要时关节腔注射',   '2026-12-10 10:00:00'),
(3, 6,  2, 1, '咳嗽咳痰五天，夜间明显',             '急性支气管炎',                          '口服抗生素三天，注意休息，一周后复诊',       '2026-12-09 09:20:00'),
(4, 7,  3, 2, '咽痛伴发热两天，最高 38.5℃',         '急性化脓性扁桃体炎',                    '多饮水，口服抗生素，体温超过 38.5℃ 用退热药', '2026-12-11 09:40:00'),
(5, 8,  4, 1, '血压控制不佳，头晕',                 '原发性高血压 2 级（高危）',              '调整降压方案，每日监测血压并记录',           '2026-12-12 09:10:00'),
(6, 9,  1, 2, '胃部隐痛、反酸两周',                 '慢性胃炎伴反流',                        '规律饮食，避免辛辣，四周后复查胃镜',         '2026-12-13 15:20:00'),
(7, 10, 2, 1, '口渴多饮、血糖偏高复诊',             '2 型糖尿病',                            '控制饮食，继续二甲双胍，三个月后查糖化血红蛋白', '2026-12-14 08:30:00');

INSERT INTO prescription (id, record_id, patient_id, doctor_id, total_amount, status, create_time) VALUES
(1, 1, 1, 1, 293.10, 'ISSUED',    '2026-12-07 09:45:00'),
(2, 3, 2, 1,  63.80, 'DISPENSED', '2026-12-09 09:35:00');

INSERT INTO prescription_item (prescription_id, medicine_id, quantity, dosage, unit_price, amount) VALUES
(1, 3, 2, '每日一次，每次一片，睡前服', 46.80, 93.60),
(1, 8, 2, '每日一次，每次一片，晨服',   38.50, 77.00),
(1, 1, 3, '每日三次，每次两粒，饭后服', 18.50, 55.50),
(1, 5, 8, '静脉滴注，每日一次',          5.60, 44.80),
(1, 2, 1, '疼痛时服用，每次一粒',       22.00, 22.00),
(2, 2, 2, '每日两次，每次一粒',         22.00, 44.00),
(2, 7, 1, '每日三次，每次一袋，温水冲服', 19.80, 19.80);

INSERT INTO admission (id, patient_id, dept_id, doctor_id, bed_no, diagnosis, admit_time, discharge_time, deposit, status) VALUES
(1, 4, 2, 2, 'A-302-1', '右膝骨关节炎（重度）', '2026-12-10 09:30:00', NULL,                  5000.00, 'IN_HOSPITAL'),
(2, 1, 1, 1, 'B-201-2', '不稳定型心绞痛',       '2026-12-01 10:20:00', '2026-12-05 11:00:00', 3000.00, 'DISCHARGED');

INSERT INTO bill (bill_no, patient_id, biz_type, biz_id, amount, pay_method, status, operator_id, pay_time, create_time) VALUES
('B20261207000001', 1, 'REG',         1,   30.00, 'CASH',   'PAID',   1, '2026-12-07 08:42:00', '2026-12-06 09:12:00'),
('B20261207000002', 1, 'ADMISSION',   2, 3000.00, 'CARD',   'PAID',   1, '2026-12-01 10:05:00', '2026-12-01 10:20:00'),
('B20261207000003', 4, 'ADMISSION',   1, 5000.00, 'ALIPAY', 'PAID',   1, '2026-12-10 09:25:00', '2026-12-10 09:30:00'),
('B20261209000004', 2, 'REG',         6,   30.00, 'WECHAT', 'PAID',   4, '2026-12-09 08:45:00', '2026-12-09 08:30:00'),
('B20261209000005', 2, 'PRESCRIPTION',2,   63.80, 'CASH',   'PAID',   4, '2026-12-09 11:20:00', '2026-12-09 09:35:00'),
('B20261210000006', 4, 'REG',         4,   20.00, 'WECHAT', 'PAID',   4, '2026-12-10 08:35:00', '2026-12-09 10:05:00'),
('B20261211000007', 3, 'REG',         7,   20.00, 'CASH',   'PAID',   4, '2026-12-11 08:20:00', '2026-12-10 09:00:00'),
('B20261212000008', 4, 'REG',         8,   30.00, 'ALIPAY', 'PAID',   4, '2026-12-12 08:10:00', '2026-12-11 14:12:00'),
('B20261213000009', 1, 'REG',         9,   20.00, 'CASH',   'PAID',   4, '2026-12-13 14:05:00', '2026-12-12 17:05:00'),
('B20261214000010', 2, 'REG',        10,   30.00, 'WECHAT', 'PAID',   4, '2026-12-14 07:55:00', '2026-12-14 07:50:00'),
('B20261207000011', 1, 'PRESCRIPTION',1,  293.10, NULL,     'UNPAID', NULL, NULL,               '2026-12-07 09:45:00'),
('B20261214000012', 2, 'REG',         2,   20.00, NULL,     'UNPAID', NULL, NULL,               '2026-12-13 16:40:00'),
('B20261214000013', 3, 'REG',         3,   30.00, NULL,     'UNPAID', NULL, NULL,               '2026-12-14 08:15:00'),
('B20261214000014', 3, 'REG',        11,   30.00, NULL,     'UNPAID', NULL, NULL,               '2026-12-14 09:20:00'),
('B20261214000015', 4, 'REG',        12,   20.00, NULL,     'UNPAID', NULL, NULL,               '2026-12-14 09:35:00');
