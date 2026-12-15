package top.hcode.hoj.dao.problem;

import top.hcode.hoj.pojo.entity.problem.ProblemCount;
import top.hcode.hoj.mapper.ProblemCountMapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Service
public class ProblemCountEntityService extends ServiceImpl<ProblemCountMapper, ProblemCount> {

    public ProblemCount getContestProblemCount(Long pid, Long cpid, Long cid) {
        return baseMapper.getContestProblemCount(pid,cpid, cid);
    }
}
