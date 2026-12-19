package com.lunorin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lunorin.pojo.Annotation;
import com.lunorin.vo.AnnotationView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

//图像标注数据访问
@Mapper
public interface AnnotationMapper extends BaseMapper<Annotation> {

    //查询某图像的全部标注（带标注者显示名）
    @Select("select a.id, a.image_id, a.annotator_id, a.content, a.angle, a.created_at, " +
            "u.display_name as annotator_display_name " +
            "from annotations a left join users u on u.id = a.annotator_id " +
            "where a.image_id = #{imageId} order by a.created_at asc, a.id asc")
    List<AnnotationView> selectViewsByImageId(@Param("imageId") Long imageId);

    //批量查询多张图像的标注（带标注者显示名）
    @Select("<script>" +
            "select a.id, a.image_id, a.annotator_id, a.content, a.angle, a.created_at, " +
            "u.display_name as annotator_display_name " +
            "from annotations a left join users u on u.id = a.annotator_id " +
            "where a.image_id in " +
            "<foreach collection='imageIds' item='imageId' open='(' separator=',' close=')'>#{imageId}</foreach>" +
            " order by a.created_at asc, a.id asc" +
            "</script>")
    List<AnnotationView> selectViewsByImageIds(@Param("imageIds") List<Long> imageIds);
}