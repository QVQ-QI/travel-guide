package com.lzq.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.PageResult;
import com.lzq.travel.dto.GuideDTO;
import com.lzq.travel.entity.*;
import com.lzq.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class GuideService {
    @Autowired private GuideMapper guideMapper;
    @Autowired private GuideImageMapper guideImageMapper;
    @Autowired private GuideTagMapper guideTagMapper;
    @Autowired private UserMapper userMapper;
    @Autowired private CommentMapper commentMapper;
    @Autowired private CategoryMapper categoryMapper;
    @Autowired private TagMapper tagMapper;
    @Autowired private LikeRecordMapper likeRecordMapper;
    @Autowired private CollectRecordMapper collectRecordMapper;
    @Autowired private DestinationMapper destinationMapper;
    @Autowired private UserFollowMapper userFollowMapper;
    @Autowired private ReportMapper reportMapper;
    @Autowired private BrowseHistoryMapper browseHistoryMapper;
    @Autowired private NotificationService notificationService;

    /** 公开攻略列表：仅审核通过(status=2)，支持关键词/分类/目的地/标签筛选 */
    public PageResult<Map<String,Object>> list(Integer current, Integer size, String keyword,
                                               Long categoryId, Long destinationId, Long tagId) {
        Page<Guide> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Guide> qw = new LambdaQueryWrapper<>();
        qw.eq(Guide::getStatus, 2);
        qw.like(keyword != null && !keyword.isBlank(), Guide::getTitle, keyword);
        // 分类支持两级：点一级分类时把它下面的子分类一起带上，否则父分类永远筛不出子分类的攻略
        if (categoryId != null) {
            List<Long> catIds = new ArrayList<>();
            catIds.add(categoryId);
            for (Category c : categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                    .eq(Category::getParentId, categoryId))) catIds.add(c.getId());
            qw.in(Guide::getCategoryId, catIds);
        }
        qw.eq(destinationId != null, Guide::getDestinationId, destinationId);
        // 标签多对多，先取该标签下的攻略 id 再回查；一个标签都没挂时直接返回空页，不必打库
        if (tagId != null) {
            List<Long> ids = guideTagMapper.selectList(new LambdaQueryWrapper<GuideTag>()
                            .eq(GuideTag::getTagId, tagId)).stream()
                    .map(GuideTag::getGuideId).distinct().toList();
            if (ids.isEmpty()) return PageResult.empty(page.getCurrent(), page.getSize());
            qw.in(Guide::getId, ids);
        }
        qw.orderByDesc(Guide::getIsTop).orderByDesc(Guide::getIsEssence).orderByDesc(Guide::getCreateTime);
        IPage<Guide> p = guideMapper.selectPage(page, qw);
        PageResult<Map<String,Object>> result = new PageResult<>();
        result.setRecords(p.getRecords().stream().map(this::toCard).toList());
        result.setTotal(p.getTotal()); result.setSize(p.getSize()); result.setCurrent(p.getCurrent());
        return result;
    }

    private Map<String,Object> toCard(Guide g) {
        Map<String,Object> m = new HashMap<>();
        m.put("id", g.getId()); m.put("title", g.getTitle()); m.put("summary", g.getSummary());
        m.put("coverImage", g.getCoverImage()); m.put("viewCount", g.getViewCount());
        m.put("likeCount", g.getLikeCount()); m.put("collectCount", g.getCollectCount());
        m.put("commentCount", g.getCommentCount()); m.put("isTop", g.getIsTop());
        m.put("isEssence", g.getIsEssence()); m.put("createTime", g.getCreateTime());
        User u = userMapper.selectById(g.getUserId());
        m.put("authorId", g.getUserId());
        m.put("authorName", u == null ? "匿名" : (u.getNickname() == null ? u.getUsername() : u.getNickname()));
        m.put("authorAvatar", u == null ? null : u.getAvatar());
        return m;
    }

    /** 攻略详情：浏览量+1，返回正文/图片/标签 */
    @Transactional
    public Map<String,Object> detail(Long id, Long viewerId) {
        Guide g = guideMapper.selectById(id);
        if (g == null || (g.getStatus() != 2 && !(viewerId != null && Objects.equals(g.getUserId(), viewerId))))
            throw new BusinessException("攻略不存在或未通过审核");
        // 作者预览草稿/驳回稿不该把浏览量刷上去，只有公开稿才计数
        if (Integer.valueOf(2).equals(g.getStatus())) {
            g.setViewCount(g.getViewCount() == null ? 1 : g.getViewCount() + 1);
            guideMapper.updateById(g);
        }
        Map<String,Object> m = toCard(g);
        m.put("content", g.getContent()); m.put("status", g.getStatus());
        // 作者本人靠 userId 判断是否展示"编辑"入口，缺了它按钮永远不出现
        m.put("userId", g.getUserId());
        m.put("categoryId", g.getCategoryId()); m.put("destinationId", g.getDestinationId());
        // 详情页要给出「所属目的地」入口，只回 id 前端没法显示名字
        if (g.getDestinationId() != null) {
            Destination d = destinationMapper.selectById(g.getDestinationId());
            m.put("destinationName", d == null ? null : d.getName());
        }
        m.put("images", guideImageMapper.selectList(new LambdaQueryWrapper<GuideImage>()
                .eq(GuideImage::getGuideId, id).orderByAsc(GuideImage::getSortOrder)).stream().map(GuideImage::getImageUrl).toList());
        List<GuideTag> relations = guideTagMapper.selectList(
                new LambdaQueryWrapper<GuideTag>().eq(GuideTag::getGuideId, id));
        // 标签要能点进聚合页，光有名字不够，一并把 id 带出去
        List<Map<String,Object>> tagList = new ArrayList<>();
        for (GuideTag gt : relations) {
            Tag t = tagMapper.selectById(gt.getTagId());
            if (t == null) continue;
            Map<String,Object> tm = new HashMap<>();
            tm.put("id", t.getId());
            tm.put("tagName", t.getTagName());
            tagList.add(tm);
        }
        m.put("tagList", tagList);
        m.put("tags", tagList.stream().map(x -> x.get("tagName")).toList());
        // 编辑页回填用：标签名只够展示，改标签必须拿到 id
        m.put("tagIds", relations.stream().map(GuideTag::getTagId).toList());
        if (viewerId != null) {
            m.put("liked", likeRecordMapper.selectCount(new LambdaQueryWrapper<LikeRecord>()
                    .eq(LikeRecord::getUserId, viewerId).eq(LikeRecord::getTargetType, 1).eq(LikeRecord::getTargetId, id)) > 0);
            m.put("collected", collectRecordMapper.selectCount(new LambdaQueryWrapper<CollectRecord>()
                    .eq(CollectRecord::getUserId, viewerId).eq(CollectRecord::getTargetType, 1).eq(CollectRecord::getTargetId, id)) > 0);
            // 详情页作者行的「关注」按钮，状态跟详情一起回来，省一次往返
            m.put("authorFollowed", !Objects.equals(viewerId, g.getUserId())
                    && userFollowMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                    .eq(UserFollow::getFollowerId, viewerId).eq(UserFollow::getFolloweeId, g.getUserId())) > 0);
        }
        return m;
    }

    /** 发布攻略：status=0 存草稿，其余进待审 */
    @Transactional
    public Long publish(GuideDTO dto, Long userId) {
        boolean draft = Integer.valueOf(0).equals(dto.getStatus());
        checkFields(dto, draft);
        Guide g = new Guide();
        g.setUserId(userId); g.setTitle(title(dto)); g.setSummary(dto.getSummary());
        g.setContent(dto.getContent() == null ? "" : dto.getContent());
        g.setCoverImage(dto.getCoverImage());
        g.setCategoryId(dto.getCategoryId()); g.setDestinationId(dto.getDestinationId());
        g.setStatus(draft ? 0 : 1); g.setCreateTime(LocalDateTime.now());
        guideMapper.insert(g);
        saveImagesAndTags(g.getId(), dto);
        return g.getId();
    }

    /** 标题可以为空存草稿，但列表里得有个能认的名字 */
    private String title(GuideDTO dto) {
        return dto.getTitle() == null || dto.getTitle().isBlank() ? "未命名攻略" : dto.getTitle().trim();
    }

    private void checkFields(GuideDTO dto, boolean draft) {
        boolean noTitle = dto.getTitle() == null || dto.getTitle().isBlank();
        boolean noContent = dto.getContent() == null || dto.getContent().isBlank();
        if (!draft) {
            if (noTitle) throw new BusinessException("标题不能为空");
            if (noContent) throw new BusinessException("正文不能为空");
        } else if (noTitle && noContent) {
            // 空草稿没有意义，也避免误点存出一堆空记录
            throw new BusinessException("先写点内容再存草稿");
        }
    }

    /** 编辑攻略：仅作者本人；存草稿仍是草稿，否则重新待审 */
    @Transactional
    public void update(GuideDTO dto, Long userId, boolean admin) {
        Guide g = guideMapper.selectById(dto.getId());
        if (g == null) throw new BusinessException("攻略不存在");
        if (!admin && !Objects.equals(g.getUserId(), userId)) throw new BusinessException(403, "只能编辑自己的攻略");
        boolean draft = Integer.valueOf(0).equals(dto.getStatus());
        checkFields(dto, draft);
        g.setTitle(title(dto)); g.setSummary(dto.getSummary());
        g.setContent(dto.getContent() == null ? "" : dto.getContent());
        g.setCoverImage(dto.getCoverImage()); g.setCategoryId(dto.getCategoryId());
        g.setDestinationId(dto.getDestinationId()); g.setStatus(draft ? 0 : 1);
        g.setUpdateTime(LocalDateTime.now());
        guideMapper.updateById(g);
        guideImageMapper.delete(new LambdaQueryWrapper<GuideImage>().eq(GuideImage::getGuideId, g.getId()));
        guideTagMapper.delete(new LambdaQueryWrapper<GuideTag>().eq(GuideTag::getGuideId, g.getId()));
        saveImagesAndTags(g.getId(), dto);
    }

    private void saveImagesAndTags(Long guideId, GuideDTO dto) {
        if (dto.getImages() != null) {
            int i = 0;
            for (String url : dto.getImages()) {
                if (url == null || url.isBlank()) continue;
                guideImageMapper.insert(new GuideImage(null, guideId, url, i++));
            }
        }
        if (dto.getTagIds() != null) for (Long tid : dto.getTagIds())
            guideTagMapper.insert(new GuideTag(null, guideId, tid));
    }

    /** 删除攻略：级联清理关联记录 */
    @Transactional
    public void delete(Long id, Long userId, boolean admin) {
        Guide g = guideMapper.selectById(id);
        if (g == null) throw new BusinessException("攻略不存在");
        if (!admin && !Objects.equals(g.getUserId(), userId)) throw new BusinessException(403, "只能删除自己的攻略");
        guideMapper.deleteById(id);
        guideImageMapper.delete(new LambdaQueryWrapper<GuideImage>().eq(GuideImage::getGuideId, id));
        guideTagMapper.delete(new LambdaQueryWrapper<GuideTag>().eq(GuideTag::getGuideId, id));
        commentMapper.delete(new LambdaQueryWrapper<Comment>().eq(Comment::getGuideId, id));
        likeRecordMapper.delete(new LambdaQueryWrapper<LikeRecord>().eq(LikeRecord::getTargetType, 1).eq(LikeRecord::getTargetId, id));
        collectRecordMapper.delete(new LambdaQueryWrapper<CollectRecord>().eq(CollectRecord::getTargetType, 1).eq(CollectRecord::getTargetId, id));
        // 足迹跟着内容一起清，否则用户会在足迹里看到一堆「内容已删除」
        browseHistoryMapper.delete(new LambdaQueryWrapper<BrowseHistory>().eq(BrowseHistory::getTargetType, 1).eq(BrowseHistory::getTargetId, id));
    }

    /** 我发布的攻略：status 为空取全部；status=-1 表示「未通过」（已驳回 3 + 已下架 4） */
    public PageResult<Map<String,Object>> myGuides(Long userId, Integer status, Integer current, Integer size) {
        Page<Guide> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        boolean failed = status != null && status == -1;
        IPage<Guide> p = guideMapper.selectPage(page, new LambdaQueryWrapper<Guide>()
                .eq(Guide::getUserId, userId)
                .eq(status != null && !failed, Guide::getStatus, status)
                .in(failed, Guide::getStatus, 3, 4)
                .orderByDesc(Guide::getCreateTime));
        Map<Long, Integer> appeals = appealStatus(userId, p.getRecords());
        PageResult<Map<String,Object>> r = new PageResult<>();
        r.setRecords(p.getRecords().stream().map(g -> {
            Map<String,Object> m = toCard(g);
            m.put("status", g.getStatus());
            m.put("auditRemark", g.getAuditRemark());
            // 被下架/驳回的攻略要显示申诉进度，避免作者重复提交
            m.put("appealStatus", appeals.get(g.getId()));
            return m;
        }).toList());
        r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 批量取本人对这批攻略的最新申诉状态：0待复核 1已通过 2未通过 */
    private Map<Long, Integer> appealStatus(Long userId, List<Guide> guides) {
        List<Long> ids = new ArrayList<>();
        for (Guide g : guides) if (g.getStatus() != null && (g.getStatus() == 3 || g.getStatus() == 4)) ids.add(g.getId());
        Map<Long, Integer> out = new HashMap<>();
        if (ids.isEmpty()) return out;
        for (Report r : reportMapper.selectList(new LambdaQueryWrapper<Report>()
                .eq(Report::getKind, 2).eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, "GUIDE").in(Report::getTargetId, ids)
                .orderByDesc(Report::getId))) {
            out.putIfAbsent(r.getTargetId(), r.getStatus());
        }
        return out;
    }

    /** 管理员：按状态查询攻略 */
    public PageResult<Map<String,Object>> adminList(Integer status, String keyword, Integer current, Integer size) {
        Page<Guide> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Guide> qw = new LambdaQueryWrapper<>();
        // 草稿是作者没写完的东西，不进审核池，管理员也无需看到
        qw.ne(Guide::getStatus, 0)
          .eq(status != null, Guide::getStatus, status)
          .like(keyword != null && !keyword.isBlank(), Guide::getTitle, keyword == null ? null : keyword.trim())
          .orderByDesc(Guide::getCreateTime);
        IPage<Guide> p = guideMapper.selectPage(page, qw);
        PageResult<Map<String,Object>> r = new PageResult<>();
        r.setRecords(p.getRecords().stream().map(g -> {
            Map<String,Object> m = toCard(g);
            m.put("status", g.getStatus());
            m.put("auditRemark", g.getAuditRemark());
            return m;
        }).toList());
        r.setTotal(p.getTotal()); r.setSize(p.getSize()); r.setCurrent(p.getCurrent());
        return r;
    }

    /** 审核：status 2通过 / 3驳回 / 4下架 */
    @Transactional
    public void audit(Long id, Integer status, String remark, Long adminId) {
        Guide g = guideMapper.selectById(id);
        if (g == null) throw new BusinessException("攻略不存在");
        if (status == null || !(status == 2 || status == 3 || status == 4)) throw new BusinessException("审核状态不合法");
        g.setStatus(status); g.setAuditBy(adminId); g.setAuditTime(LocalDateTime.now()); g.setAuditRemark(remark);
        guideMapper.updateById(g);

        // 审核结果是作者最关心的一条消息，通过/驳回/下架都要告诉他为什么。
        // 标题不写攻略名，攻略名由列表右下角统一展示，避免同一句话出现两遍。
        String title = status == 2 ? "你的攻略已通过审核"
                : status == 3 ? "你的攻略未通过审核" : "你的攻略已被下架";
        String content = remark == null || remark.isBlank()
                ? (status == 2 ? "读者现在可以在攻略列表里看到它了" : null)
                : remark;
        notificationService.notify(g.getUserId(), adminId, "AUDIT", title, content, "GUIDE", id);
    }

    /** 置顶/加精 */
    public void mark(Long id, String type, Integer value) {
        Guide g = guideMapper.selectById(id);
        if (g == null) throw new BusinessException("攻略不存在");
        int v = value == null || value == 0 ? 0 : 1;
        if ("top".equalsIgnoreCase(type)) g.setIsTop(v);
        else if ("essence".equalsIgnoreCase(type)) g.setIsEssence(v);
        else throw new BusinessException("标记类型不合法");
        guideMapper.updateById(g);
    }

    public List<Category> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>().eq(Category::getStatus, 1).orderByAsc(Category::getSortOrder));
    }

    /** 标签列表，带该标签下已公开攻略数——筛选条和标签页都要用它排序/展示 */
    public List<Map<String,Object>> tags() {
        List<Tag> list = tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                .eq(Tag::getStatus, 1).orderByAsc(Tag::getId));
        List<Map<String,Object>> out = new ArrayList<>();
        if (list.isEmpty()) return out;
        // 草稿和待审不该算进标签热度，先把公开攻略的 id 圈出来
        Set<Long> publicIds = new HashSet<>(guideMapper.selectList(new LambdaQueryWrapper<Guide>()
                .eq(Guide::getStatus, 2)).stream().map(Guide::getId).toList());
        Map<Long, Integer> count = new HashMap<>();
        if (!publicIds.isEmpty()) {
            for (GuideTag gt : guideTagMapper.selectList(new LambdaQueryWrapper<GuideTag>()
                    .in(GuideTag::getTagId, list.stream().map(Tag::getId).toList()))) {
                if (publicIds.contains(gt.getGuideId())) count.merge(gt.getTagId(), 1, Integer::sum);
            }
        }
        for (Tag t : list) {
            Map<String,Object> m = new HashMap<>();
            m.put("id", t.getId());
            m.put("tagName", t.getTagName());
            m.put("guideCount", count.getOrDefault(t.getId(), 0));
            out.add(m);
        }
        // 有内容的标签排前面，空标签留作编辑页可选，不至于一屏全是 0
        out.sort((a, b) -> Integer.compare((Integer) b.get("guideCount"), (Integer) a.get("guideCount")));
        return out;
    }

    /** 标签聚合页：标签自身信息 + 该标签下的公开攻略 */
    public Map<String,Object> tagDetail(Long tagId, Integer current, Integer size) {
        Tag t = tagMapper.selectById(tagId);
        if (t == null || !Integer.valueOf(1).equals(t.getStatus())) throw new BusinessException("标签不存在");
        PageResult<Map<String,Object>> p = list(current, size, null, null, null, tagId);
        Map<String,Object> m = new HashMap<>();
        m.put("id", t.getId());
        m.put("tagName", t.getTagName());
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        m.put("current", p.getCurrent());
        m.put("size", p.getSize());
        // 相关标签：排除自己，取攻略数最多的 6 个，供标签页底部引导
        m.put("related", tags().stream().filter(x -> !Objects.equals(x.get("id"), tagId)).limit(6).toList());
        return m;
    }
}
