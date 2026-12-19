package com.lunorin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lunorin.pojo.Image;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

//图像数据访问
@Mapper
public interface ImageMapper extends BaseMapper<Image> {

    //将超过截止时间仍未标注的付费任务置为已过期
    @Update("update images set status = 'expired' where annotation_mode = 'paid' and status = 'assigned' " +
            "and deadline is not null and deadline < #{now}")
    int expireOverdue(@Param("now") LocalDateTime now);

    //分享者图像分页列表
    @Select("<script>" +
            "select * from images where sharer_id = #{sharerId} " +
            "<if test='status != null and status != \"\"'> and status = #{status}</if>" +
            " order by created_at desc, id desc limit #{offset}, #{size}" +
            "</script>")
    List<Image> selectSharerPage(@Param("sharerId") Long sharerId, @Param("status") String status,
                                 @Param("offset") int offset, @Param("size") int size);

    //分享者图像总数
    @Select("<script>" +
            "select count(*) from images where sharer_id = #{sharerId} " +
            "<if test='status != null and status != \"\"'> and status = #{status}</if>" +
            "</script>")
    long countSharerImages(@Param("sharerId") Long sharerId, @Param("status") String status);

    //标注者待标注任务：付费指定给自己的任务 + 免费待标注池
    @Select("select * from images where " +
            "(annotation_mode = 'paid' and paid_annotator_id = #{annotatorId} and status = 'assigned') " +
            "or (annotation_mode = 'free' and status = 'pending') " +
            "order by created_at desc, id desc limit #{offset}, #{size}")
    List<Image> selectPendingTasks(@Param("annotatorId") Long annotatorId,
                                   @Param("offset") int offset, @Param("size") int size);

    //标注者待标注任务总数
    @Select("select count(*) from images where " +
            "(annotation_mode = 'paid' and paid_annotator_id = #{annotatorId} and status = 'assigned') " +
            "or (annotation_mode = 'free' and status = 'pending')")
    long countPendingTasks(@Param("annotatorId") Long annotatorId);

    //标注者已完成任务：自己提交过标注的图像
    @Select("select distinct i.* from images i " +
            "join annotations a on a.image_id = i.id and a.annotator_id = #{annotatorId} " +
            "order by i.created_at desc, i.id desc limit #{offset}, #{size}")
    List<Image> selectDoneTasks(@Param("annotatorId") Long annotatorId,
                                @Param("offset") int offset, @Param("size") int size);

    //标注者已完成任务总数
    @Select("select count(distinct i.id) from images i " +
            "join annotations a on a.image_id = i.id and a.annotator_id = #{annotatorId}")
    long countDoneTasks(@Param("annotatorId") Long annotatorId);

    //标注者全部任务：待标注任务与自己完成过的图像
    @Select("select distinct i.* from images i " +
            "left join annotations a on a.image_id = i.id and a.annotator_id = #{annotatorId} " +
            "where (i.annotation_mode = 'paid' and i.paid_annotator_id = #{annotatorId} " +
            "and i.status in ('assigned','annotated')) " +
            "or (i.annotation_mode = 'free' and (i.status = 'pending' or a.id is not null)) " +
            "order by i.created_at desc, i.id desc limit #{offset}, #{size}")
    List<Image> selectAllTasks(@Param("annotatorId") Long annotatorId,
                               @Param("offset") int offset, @Param("size") int size);

    //标注者全部任务总数
    @Select("select count(distinct i.id) from images i " +
            "left join annotations a on a.image_id = i.id and a.annotator_id = #{annotatorId} " +
            "where (i.annotation_mode = 'paid' and i.paid_annotator_id = #{annotatorId} " +
            "and i.status in ('assigned','annotated')) " +
            "or (i.annotation_mode = 'free' and (i.status = 'pending' or a.id is not null))")
    long countAllTasks(@Param("annotatorId") Long annotatorId);

    //公共图像分页查询，支持按描述或标注内容搜索
    @Select("<script>" +
            "select * from images " +
            "<where>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            " and (description like concat('%', #{keyword}, '%') or exists (" +
            "select 1 from annotations a where a.image_id = images.id " +
            "and a.content like concat('%', #{keyword}, '%')))" +
            "</if>" +
            "</where> order by created_at desc, id desc limit #{offset}, #{size}" +
            "</script>")
    List<Image> selectPublicPage(@Param("keyword") String keyword,
                                 @Param("offset") int offset, @Param("size") int size);

    //公共图像总数
    @Select("<script>" +
            "select count(*) from images " +
            "<where>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            " and (description like concat('%', #{keyword}, '%') or exists (" +
            "select 1 from annotations a where a.image_id = images.id " +
            "and a.content like concat('%', #{keyword}, '%')))" +
            "</if>" +
            "</where>" +
            "</script>")
    long countPublicImages(@Param("keyword") String keyword);
}