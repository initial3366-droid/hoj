package top.hcode.hoj.dao;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.JudgeMapper;
import top.hcode.hoj.pojo.entity.judge.Judge;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Service
public class JudgeEntityService extends ServiceImpl<JudgeMapper, Judge> {

}
