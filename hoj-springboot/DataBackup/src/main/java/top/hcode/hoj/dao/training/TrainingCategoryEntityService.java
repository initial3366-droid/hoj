package top.hcode.hoj.dao.training;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.TrainingCategoryMapper;
import top.hcode.hoj.pojo.entity.training.TrainingCategory;


/**
 * @Author: Himit_ZH
 * @Date: 2021/11/20 12:15
 * @Description:
 */
@Service
public class TrainingCategoryEntityService extends ServiceImpl<TrainingCategoryMapper, TrainingCategory> {


    public TrainingCategory getTrainingCategoryByTrainingId(Long tid) {
        return baseMapper.getTrainingCategoryByTrainingId(tid);
    }
}