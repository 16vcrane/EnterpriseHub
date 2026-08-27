package com.enterprisehub.ai.mapper;

import com.enterprisehub.ai.vo.AiStatisticRowVo;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiAnalyticsMapper {

    @Select("""
            <script>
            select coalesce(d.dept_name, concat('Department #', a.department_id)) as label,
                   count(*) as count
            from business_application a
            left join sys_department d on d.id = a.department_id and d.deleted = 0
            where a.deleted = 0
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.applicant_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by a.department_id, d.dept_name
            order by count desc, a.department_id asc
            </script>
            """)
    List<AiStatisticRowVo> applicationCountByDepartment(
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select a.type as label, coalesce(sum(a.amount), 0) as amount
            from business_application a
            where a.deleted = 0
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.applicant_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by a.type
            order by amount desc, a.type asc
            </script>
            """)
    List<AiStatisticRowVo> applicationAmountByType(
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select date_format(i.expense_date, '%Y-%m') as label, coalesce(sum(i.amount), 0) as amount
            from expense_item i
            join expense e on e.id = i.expense_id and e.deleted = 0
            join business_application a on a.id = e.application_id and a.deleted = 0
            where i.expense_date &gt;= #{startedDate}
              and i.expense_date &lt; #{endedDate}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.applicant_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by date_format(i.expense_date, '%Y-%m')
            order by label asc
            </script>
            """)
    List<AiStatisticRowVo> expenseAmountByMonth(
            @Param("startedDate") LocalDate startedDate,
            @Param("endedDate") LocalDate endedDate,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select 'NEXT_90_DAYS' as label, count(*) as count
            from contract c
            where c.deleted = 0
              and c.status in ('ACTIVE', 'EXPIRING')
              and c.end_date &gt;= #{startedDate}
              and c.end_date &lt; #{endedDate}
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and c.owner_id = #{userId}
                </when>
                <otherwise>
                  and c.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            </script>
            """)
    List<AiStatisticRowVo> contractExpiringCount(
            @Param("startedDate") LocalDate startedDate,
            @Param("endedDate") LocalDate endedDate,
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );

    @Select("""
            <script>
            select a.status as label, count(*) as count
            from asset a
            where a.deleted = 0
            <if test="allScope == false">
              <choose>
                <when test="selfScope">
                  and a.custodian_id = #{userId}
                </when>
                <otherwise>
                  and a.department_id in
                  <foreach collection="departmentIds" item="departmentId" open="(" separator="," close=")">
                    #{departmentId}
                  </foreach>
                </otherwise>
              </choose>
            </if>
            group by a.status
            order by a.status asc
            </script>
            """)
    List<AiStatisticRowVo> assetStatusSummary(
            @Param("allScope") boolean allScope,
            @Param("selfScope") boolean selfScope,
            @Param("userId") Long userId,
            @Param("departmentIds") List<Long> departmentIds
    );
}
