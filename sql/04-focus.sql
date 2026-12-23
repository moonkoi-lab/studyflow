-- 第 24 阶段增量迁移。先选择已初始化的目标库，禁止使用 --force。
-- 时间轴采用 UTC Unix 毫秒，避免多次暂停累计舍入误差。
CREATE TABLE focus_session (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  request_id CHAR(36) NOT NULL COMMENT '开始请求幂等键',
  minutes INT NOT NULL CHECK (minutes IN (25,50,90)),
  state VARCHAR(12) NOT NULL CHECK (state IN ('RUNNING','PAUSED','COMPLETED','ENDED')),
  started_ms BIGINT NOT NULL,
  changed_ms BIGINT NOT NULL COMMENT '最近状态转换，终态即结束时间',
  elapsed_ms BIGINT NOT NULL DEFAULT 0 COMMENT '已封口片段的有效时长',
  version INT NOT NULL DEFAULT 0,
  active_user BIGINT GENERATED ALWAYS AS
    (IF(state IN ('RUNNING','PAUSED'),user_id,NULL)) STORED,
  UNIQUE KEY uq_focus_active(active_user),
  UNIQUE KEY uq_focus_request(user_id,request_id),
  KEY ix_focus_history(user_id,id),
  FOREIGN KEY (user_id) REFERENCES app_user(id),
  CHECK (elapsed_ms BETWEEN 0 AND minutes*60000 AND changed_ms>=started_ms)
) ENGINE=InnoDB COMMENT='专注会话，一个用户至多一个活动会话';

CREATE TABLE focus_segment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  start_ms BIGINT NOT NULL,
  end_ms BIGINT NOT NULL,
  FOREIGN KEY (session_id) REFERENCES focus_session(id),
  KEY ix_focus_segment(session_id,end_ms),
  CHECK (end_ms>=start_ms)
) ENGINE=InnoDB COMMENT='已结束的运行片段，暂停区间不写入';

CREATE TABLE focus_reward (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  ordinal_no INT NOT NULL CHECK (ordinal_no BETWEEN 1 AND 3),
  earned_ms BIGINT NOT NULL,
  seed INT NOT NULL COMMENT '稳定堆叠和旋转的随机种子',
  UNIQUE KEY uq_focus_reward(session_id,ordinal_no),
  FOREIGN KEY (session_id) REFERENCES focus_session(id)
) ENGINE=InnoDB COMMENT='归属与尺寸通过专注会话推导';
