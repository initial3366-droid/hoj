package top.hcode.hoj.dao.training;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.TrainingRecordMapper;
import top.hcode.hoj.pojo.entity.training.TrainingRecord;
import top.hcode.hoj.pojo.vo.TrainingRecordVO;

import java.util.List;

/**
 * @Author: Himit_ZH
 * @Date: 2021/11/21 23:39
 * @Description:
 */
@Service
public class TrainingRecordEntityService extends ServiceImpl<TrainingRecordMapper, TrainingRecord> {


    public List<TrainingRecordVO> getTrainingRecord(Long tid){
        return baseMapper.getTrainingRecord(tid);
    }

}