-- =============================================================
-- 09 关注关系与消息通知种子数据
-- 目的：让演示账号一进站就有"粉丝"和"消息"，而不是空列表
-- 幂等：先清掉脚本涉及的这几对关系再重建
-- =============================================================

USE travel_guide;
SET NAMES utf8mb4;

-- 取用户 id（脚本里反复用）
SET @demo     = (SELECT id FROM `user` WHERE username = 'demo');
SET @lin      = (SELECT id FROM `user` WHERE username = 'linxiaoman');
SET @south    = (SELECT id FROM `user` WHERE username = 'yilusouth');
SET @soda     = (SELECT id FROM `user` WHERE username = 'orange_soda');
SET @admin    = (SELECT id FROM `user` WHERE username = 'admin');

-- 1. 关注关系：三位读者关注 demo，demo 关注其中一位 -------------
DELETE FROM `user_follow` WHERE follower_id IN (@lin, @south, @soda, @demo)
                             OR followee_id IN (@lin, @south, @soda, @demo);

INSERT INTO `user_follow` (follower_id, followee_id, create_time) VALUES
  (@lin,   @demo,  DATE_SUB(NOW(), INTERVAL 6 DAY)),
  (@south, @demo,  DATE_SUB(NOW(), INTERVAL 3 DAY)),
  (@soda,  @demo,  DATE_SUB(NOW(), INTERVAL 2 HOUR)),
  (@demo,  @lin,   DATE_SUB(NOW(), INTERVAL 1 DAY));

-- 2. 计数按关系表重新校正（不依赖增量，避免历史脏数据） -----------
UPDATE `user` u SET
  u.follower_count  = (SELECT COUNT(*) FROM `user_follow` f WHERE f.followee_id = u.id),
  u.following_count = (SELECT COUNT(*) FROM `user_follow` f WHERE f.follower_id = u.id);

-- 3. 消息通知：几条真实感消息，留 2 条未读 -----------------------
DELETE FROM `notification` WHERE user_id IN (@demo, @lin, @south, @soda);

INSERT INTO `notification`
  (user_id, actor_id, type, title, content, target_type, target_id, is_read, create_time) VALUES
  -- 给 demo：三条关注 + 一条点赞 + 一条评论 + 一条审核
  (@demo,  @soda,  'FOLLOW',  '橘子汽水 关注了你',           '去看看 TA 主页里的旅行攻略', 'USER',  @soda,  0, DATE_SUB(NOW(), INTERVAL 40 MINUTE)),
  (@demo,  @south, 'LIKE',    '一路向南 赞了你的攻略',       NULL,                        'GUIDE', 1,      0, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
  (@demo,  @lin,   'COMMENT', '林小满 评论了你的攻略',       '照着这篇走了一遍，断桥早上人真的少，谢谢分享！', 'GUIDE', 1, 1, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
  (@demo,  @lin,   'FOLLOW',  '林小满 关注了你',             '去看看 TA 主页里的旅行攻略', 'USER',  @lin,   1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (@demo,  NULL,   'AUDIT',   '你的攻略已通过审核',           '读者现在可以在攻略列表里看到它了', 'GUIDE', 5, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (@demo,  @south, 'FOLLOW',  '一路向南 关注了你',           '去看看 TA 主页里的旅行攻略', 'USER',  @south, 1, DATE_SUB(NOW(), INTERVAL 3 DAY)),
  -- 给林小满：demo 关注了她
  (@lin,   @demo,  'FOLLOW',  '演示用户 关注了你',           '去看看 TA 主页里的旅行攻略', 'USER',  @demo,  0, DATE_SUB(NOW(), INTERVAL 1 DAY));
