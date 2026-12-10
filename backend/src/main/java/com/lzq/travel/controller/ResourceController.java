package com.lzq.travel.controller;

import com.lzq.travel.common.PageResult;
import com.lzq.travel.common.Result;
import com.lzq.travel.entity.Destination;
import com.lzq.travel.entity.Product;
import com.lzq.travel.entity.ScenicSpot;
import com.lzq.travel.security.RequireRole;
import com.lzq.travel.service.ResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ResourceController {
    @Autowired private ResourceService resourceService;

    @GetMapping("/destination/list")
    public Result<List<Destination>> destinations() { return Result.ok(resourceService.destinations()); }

    @GetMapping("/destination/detail/{id}")
    public Result<Map<String,Object>> destinationDetail(@PathVariable Long id) {
        return Result.ok(resourceService.destinationDetail(id));
    }

    /** 统一搜索：一次拿到景点 / 攻略 / 目的地三类结果 */
    @GetMapping("/search")
    public Result<Map<String,Object>> search(@RequestParam(required=false) String keyword) {
        return Result.ok(resourceService.search(keyword));
    }

    @GetMapping("/spot/list")
    public Result<PageResult<Map<String,Object>>> spots(
            @RequestParam(required=false) Integer current, @RequestParam(required=false) Integer size,
            @RequestParam(required=false) Long destinationId, @RequestParam(required=false) String keyword,
            @RequestParam(required=false) String sort) {
        return Result.ok(resourceService.spots(current, size, destinationId, keyword, sort));
    }
    @GetMapping("/spot/detail/{id}")
    public Result<Map<String,Object>> spotDetail(@PathVariable Long id) {
        return Result.ok(resourceService.spotDetail(id));
    }
    @GetMapping("/product/list")
    public Result<List<Product>> products(@RequestParam(required=false) Long spotId,
                                          @RequestParam(required=false) Integer current,
                                          @RequestParam(required=false) Integer size) {
        return Result.ok(resourceService.products(spotId, current, size));
    }

    /** 后台：目的地 */
    @RequireRole("ADMIN")
    @GetMapping("/admin/destinations")
    public Result<List<Destination>> adminDestinations() { return Result.ok(resourceService.adminDestinations()); }
    @RequireRole("ADMIN")
    @PostMapping("/admin/destination/save")
    public Result<Long> saveDestination(@RequestBody Destination d) { return Result.ok(resourceService.saveDestination(d)); }
    @RequireRole("ADMIN")
    @DeleteMapping("/admin/destination/{id}")
    public Result<?> deleteDestination(@PathVariable Long id) { resourceService.deleteDestination(id); return Result.ok(); }

    /** 后台：景点 */
    @RequireRole("ADMIN")
    @GetMapping("/admin/spots")
    public Result<List<ScenicSpot>> adminSpots() { return Result.ok(resourceService.adminSpots()); }
    @RequireRole("ADMIN")
    @PostMapping("/admin/spot/save")
    public Result<Long> saveSpot(@RequestBody Map<String,Object> body) {
        ScenicSpot s = new ScenicSpot();
        if (body.get("id") != null) s.setId(((Number)body.get("id")).longValue());
        s.setDestinationId(body.get("destinationId") == null ? null : ((Number)body.get("destinationId")).longValue());
        s.setName((String)body.get("name")); s.setDescription((String)body.get("description"));
        s.setCoverImage((String)body.get("coverImage")); s.setAddress((String)body.get("address"));
        s.setOpenTime((String)body.get("openTime"));
        if (body.get("ticketPrice") != null) s.setTicketPrice(new java.math.BigDecimal(body.get("ticketPrice").toString()));
        if (body.get("rating") != null) s.setRating(new java.math.BigDecimal(body.get("rating").toString()));
        if (body.get("status") != null) s.setStatus(((Number)body.get("status")).intValue());
        if (body.get("longitude") != null) s.setLongitude(new java.math.BigDecimal(body.get("longitude").toString()));
        if (body.get("latitude") != null) s.setLatitude(new java.math.BigDecimal(body.get("latitude").toString()));
        @SuppressWarnings("unchecked") List<String> images = (List<String>)body.get("images");
        return Result.ok(resourceService.saveSpot(s, images));
    }
    @RequireRole("ADMIN")
    @DeleteMapping("/admin/spot/{id}")
    public Result<?> deleteSpot(@PathVariable Long id) { resourceService.deleteSpot(id); return Result.ok(); }

    /** 后台：票种与库存 */
    @RequireRole("ADMIN")
    @GetMapping("/admin/products")
    public Result<List<Product>> adminProducts() { return Result.ok(resourceService.adminProducts()); }
    @RequireRole("ADMIN")
    @PostMapping("/admin/product/save")
    public Result<Long> saveProduct(@RequestBody Product p) { return Result.ok(resourceService.saveProduct(p)); }
    @RequireRole("ADMIN")
    @DeleteMapping("/admin/product/{id}")
    public Result<?> deleteProduct(@PathVariable Long id) { resourceService.deleteProduct(id); return Result.ok(); }
}
