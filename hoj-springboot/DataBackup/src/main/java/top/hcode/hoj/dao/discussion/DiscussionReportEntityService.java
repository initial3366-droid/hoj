package top.hcode.hoj.dao.discussion;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.mapper.DiscussionReportMapper;
import top.hcode.hoj.pojo.entity.discussion.DiscussionReport;
import top.hcode.hoj.pojo.vo.DiscussionReportVO;


/**
 * @Author: Himit_ZH
 * @Date: 2021/5/11 21:46
 * @Description:
 */
@Service
public class DiscussionReportEntityService extends ServiceImpl<DiscussionReportMapper, DiscussionReport> {


    public IPage<DiscussionReportVO> getDiscussionReportList(Integer limit, Integer currentPage) {
        Page<DiscussionReportVO> page = new Page<>(currentPage, limit);
        return baseMapper.getDiscussionReportList(page);
    }
}