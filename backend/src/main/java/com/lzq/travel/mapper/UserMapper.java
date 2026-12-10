package com.lzq.travel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lzq.travel.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
