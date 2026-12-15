package top.hcode.hoj.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import top.hcode.hoj.pojo.entity.contest.ContestRegister;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import top.hcode.hoj.pojo.vo.ContestRosterMemberVO;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Mapper
@Repository
public interface ContestRegisterMapper extends BaseMapper<ContestRegister> {

    @Select("SELECT r.id AS registrationId, u.number AS studentNumber, u.realname AS realName "
            + "FROM contest_register r JOIN user_info u ON u.uuid = r.uid "
            + "WHERE r.cid = #{cid} ORDER BY r.id")
    IPage<ContestRosterMemberVO> listRoster(Page<ContestRosterMemberVO> page, @Param("cid") Long cid);
}
