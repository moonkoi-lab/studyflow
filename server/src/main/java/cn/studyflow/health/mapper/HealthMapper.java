package cn.studyflow.health.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** @Mapper 由 MyBatis 创建代理，复用应用的数据源执行只读探测。 */
@Mapper
public interface HealthMapper {
    /**
     * 查询常量验证真实 SQL 往返，不读用户数据，也不依赖表中有记录。
     * @return 正常连接应返回 1
     * @throws org.springframework.dao.DataAccessException 无法连接或执行查询时抛出
     */
    @Select("SELECT 1")
    int ping();
}
