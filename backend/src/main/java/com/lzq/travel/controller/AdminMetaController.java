package com.lzq.travel.controller;

import com.lzq.travel.common.BusinessException;
import com.lzq.travel.common.Result;
import com.lzq.travel.security.RequireRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 后台元数据管理：标签、分类。
 * 这两类数据是攻略发布的「字典表」，以前只能改库，运营加一个分类要发 SQL，不合适。
 * 删除一律先看引用：被攻略用着的标签/分类不静默删，避免前台出现空分类和断链标签。
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
public class AdminMetaController {

    private final JdbcTemplate jdbc;

    public AdminMetaController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ==================================================================
    // 标签
    // ==================================================================
    @GetMapping("/tags")
    public Result<List<Map<String, Object>>> tags(@RequestParam(required = false) String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        String sql = "SELECT t.id, t.tag_name, t.status, " +
                "(SELECT COUNT(*) FROM guide_tag gt WHERE gt.tag_id = t.id) AS guide_count " +
                "FROM tag t " + (kw.isEmpty() ? "" : "WHERE t.tag_name LIKE ? ") +
                "ORDER BY t.status DESC, t.id ASC";
        List<Map<String, Object>> rows = kw.isEmpty()
                ? jdbc.queryForList(sql)
                : jdbc.queryForList(sql, "%" + kw + "%");

        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ((Number) r.get("id")).longValue());
            m.put("tagName", r.get("tag_name"));
            m.put("status", ((Number) r.get("status")).intValue());
            m.put("guideCount", ((Number) r.get("guide_count")).intValue());
            out.add(m);
        }
        return Result.ok(out);
    }

    @PostMapping("/tags")
    public Result<Long> createTag(@RequestBody Map<String, Object> body) {
        String name = text(body.get("tagName"));
        checkTagName(name, null);
        int status = body.get("status") == null ? 1 : Integer.parseInt(String.valueOf(body.get("status")));
        jdbc.update("INSERT INTO tag(tag_name, status) VALUES(?, ?)", name, status);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return Result.ok(id);
    }

    @PutMapping("/tags/{id}")
    public Result<?> updateTag(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE id = ?", Integer.class, id);
        if (exists == null || exists == 0) throw new BusinessException("标签不存在");
        String name = text(body.get("tagName"));
        checkTagName(name, id);
        int status = body.get("status") == null ? 1 : Integer.parseInt(String.valueOf(body.get("status")));
        jdbc.update("UPDATE tag SET tag_name = ?, status = ? WHERE id = ?", name, status, id);
        return Result.ok();
    }

    /**
     * 删除标签。默认被引用就拒绝；force=true 时连同攻略关联一起清掉。
     * 前台标签页是按 guide_tag 聚合的，残留关联会造出「0 篇攻略的标签」，所以必须清理。
     */
    @DeleteMapping("/tags/{id}")
    public Result<?> deleteTag(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE id = ?", Integer.class, id);
        if (exists == null || exists == 0) throw new BusinessException("标签不存在");
        Integer used = jdbc.queryForObject("SELECT COUNT(*) FROM guide_tag WHERE tag_id = ?", Integer.class, id);
        int n = used == null ? 0 : used;
        if (n > 0 && !force) {
            throw new BusinessException("该标签已被 " + n + " 篇攻略使用，如需删除请确认解除关联");
        }
        if (n > 0) jdbc.update("DELETE FROM guide_tag WHERE tag_id = ?", id);
        jdbc.update("DELETE FROM tag WHERE id = ?", id);
        return Result.ok();
    }

    private void checkTagName(String name, Long selfId) {
        if (name.isEmpty()) throw new BusinessException("标签名不能为空");
        if (name.length() > 20) throw new BusinessException("标签名最多 20 个字");
        Integer dup = selfId == null
                ? jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE tag_name = ?", Integer.class, name)
                : jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE tag_name = ? AND id <> ?", Integer.class, name, selfId);
        if (dup != null && dup > 0) throw new BusinessException("标签「" + name + "」已存在");
    }

    // ==================================================================
    // 分类（两级：parentId=0 为一级）
    // ==================================================================
    @GetMapping("/categories")
    public Result<List<Map<String, Object>>> categories() {
        String sql = "SELECT c.id, c.category_name, c.parent_id, c.sort_order, c.status, " +
                "(SELECT COUNT(*) FROM guide g WHERE g.category_id = c.id) AS guide_count " +
                "FROM category c ORDER BY c.parent_id ASC, c.sort_order ASC, c.id ASC";
        List<Map<String, Object>> rows = jdbc.queryForList(sql);

        List<Map<String, Object>> roots = new ArrayList<>();
        Map<Long, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ((Number) r.get("id")).longValue());
            m.put("categoryName", r.get("category_name"));
            m.put("parentId", ((Number) r.get("parent_id")).longValue());
            m.put("sortOrder", ((Number) r.get("sort_order")).intValue());
            m.put("status", ((Number) r.get("status")).intValue());
            m.put("guideCount", ((Number) r.get("guide_count")).intValue());
            m.put("children", new ArrayList<Map<String, Object>>());
            byId.put(((Number) r.get("id")).longValue(), m);
        }
        // 组装两级树；父级缺失的孤儿节点按一级处理，不让数据消失
        for (Map<String, Object> m : byId.values()) {
            long pid = (Long) m.get("parentId");
            Map<String, Object> parent = pid == 0 ? null : byId.get(pid);
            if (parent == null) roots.add(m);
            else {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> kids = (List<Map<String, Object>>) parent.get("children");
                kids.add(m);
            }
        }
        return Result.ok(roots);
    }

    @PostMapping("/categories")
    public Result<Long> createCategory(@RequestBody Map<String, Object> body) {
        String name = text(body.get("categoryName"));
        long parentId = body.get("parentId") == null ? 0L : Long.parseLong(String.valueOf(body.get("parentId")));
        int sortOrder = body.get("sortOrder") == null ? 0 : Integer.parseInt(String.valueOf(body.get("sortOrder")));
        int status = body.get("status") == null ? 1 : Integer.parseInt(String.valueOf(body.get("status")));
        checkCategoryName(name, null);
        checkParent(parentId, null);
        jdbc.update("INSERT INTO category(category_name, parent_id, sort_order, status) VALUES(?,?,?,?)",
                name, parentId, sortOrder, status);
        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return Result.ok(id);
    }

    @PutMapping("/categories/{id}")
    public Result<?> updateCategory(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE id = ?", Integer.class, id);
        if (exists == null || exists == 0) throw new BusinessException("分类不存在");
        String name = text(body.get("categoryName"));
        long parentId = body.get("parentId") == null ? 0L : Long.parseLong(String.valueOf(body.get("parentId")));
        int sortOrder = body.get("sortOrder") == null ? 0 : Integer.parseInt(String.valueOf(body.get("sortOrder")));
        int status = body.get("status") == null ? 1 : Integer.parseInt(String.valueOf(body.get("status")));
        checkCategoryName(name, id);
        checkParent(parentId, id);
        Integer kids = jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE parent_id = ?", Integer.class, id);
        if (parentId != 0 && kids != null && kids > 0) throw new BusinessException("该分类下还有子分类，不能移到其他分类下面");
        jdbc.update("UPDATE category SET category_name = ?, parent_id = ?, sort_order = ?, status = ? WHERE id = ?",
                name, parentId, sortOrder, status, id);
        return Result.ok();
    }

    /** 删除分类：还有攻略在用或还有子分类时不允许删，避免攻略变成「无分类」 */
    @DeleteMapping("/categories/{id}")
    public Result<?> deleteCategory(@PathVariable Long id) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE id = ?", Integer.class, id);
        if (exists == null || exists == 0) throw new BusinessException("分类不存在");
        Integer kids = jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE parent_id = ?", Integer.class, id);
        if (kids != null && kids > 0) throw new BusinessException("请先删除或移走该分类下的 " + kids + " 个子分类");
        Integer used = jdbc.queryForObject("SELECT COUNT(*) FROM guide WHERE category_id = ?", Integer.class, id);
        if (used != null && used > 0) throw new BusinessException("该分类下还有 " + used + " 篇攻略，请先调整这些攻略的分类");
        jdbc.update("DELETE FROM category WHERE id = ?", id);
        return Result.ok();
    }

    private void checkCategoryName(String name, Long selfId) {
        if (name.isEmpty()) throw new BusinessException("分类名不能为空");
        if (name.length() > 20) throw new BusinessException("分类名最多 20 个字");
        Integer dup = selfId == null
                ? jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE category_name = ?", Integer.class, name)
                : jdbc.queryForObject("SELECT COUNT(*) FROM category WHERE category_name = ? AND id <> ?", Integer.class, name, selfId);
        if (dup != null && dup > 0) throw new BusinessException("分类「" + name + "」已存在");
    }

    /** 只允许两级：父级必须是已存在的一级分类，不能把自己挂到自己身上 */
    private void checkParent(long parentId, Long selfId) {
        if (parentId == 0) return;
        if (selfId != null && parentId == selfId) throw new BusinessException("不能把分类挂到自己下面");
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT parent_id FROM category WHERE id = ?", parentId);
        if (rows.isEmpty()) throw new BusinessException("父分类不存在");
        long gradParent = ((Number) rows.get(0).get("parent_id")).longValue();
        if (gradParent != 0) throw new BusinessException("分类最多两级，请选择一级分类作为父级");
    }

    private String text(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
