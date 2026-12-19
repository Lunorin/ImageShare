package com.lunorin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lunorin.pojo.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

//用户数据访问
@Mapper
public interface UserMapper extends BaseMapper<User> {

    //根据用户名查询用户
    @Select("select * from users where username = #{username} limit 1")
    User findByUsername(@Param("username") String username);

    //根据邮箱查询用户
    @Select("select * from users where email = #{email} limit 1")
    User findByEmail(@Param("email") String email);

    //管理员分页查询用户列表
    @Select("<script>" +
            "select * from users " +
            "<where>" +
            "<if test='role != null and role != \"\"'> and role = #{role}</if>" +
            "<if test='authorized != null'> and authorized = #{authorized}</if>" +
            "</where>" +
            " order by id asc limit #{offset}, #{size}" +
            "</script>")
    List<User> selectUserPage(@Param("role") String role, @Param("authorized") Boolean authorized,
                             @Param("offset") int offset, @Param("size") int size);

    //管理员统计符合条件的用户总数
    @Select("<script>" +
            "select count(*) from users " +
            "<where>" +
            "<if test='role != null and role != \"\"'> and role = #{role}</if>" +
            "<if test='authorized != null'> and authorized = #{authorized}</if>" +
            "</where>" +
            "</script>")
    long countUserPage(@Param("role") String role, @Param("authorized") Boolean authorized);
}