package org.example.springboot.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/** 分类表的持久层（MyBatis） */
@Mapper
public interface CategoryMapper {

    /** 全部分类，按权重升序；分类只有 4 行且几乎不变，是最典型的"读多写极少"场景 */
    List<Map<String, Object>> findAll();
}
