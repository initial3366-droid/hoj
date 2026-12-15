package top.hcode.hoj.dao;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.ContestMapper;

import top.hcode.hoj.pojo.entity.contest.Contest;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Himit_ZH
 * @since 2020-10-23
 */
@Service
public class ContestEntityService extends ServiceImpl<ContestMapper, Contest> {

}
