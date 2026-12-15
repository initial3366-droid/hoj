package top.hcode.hoj.pojo.award;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("team_award")
public class TeamAward {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String competitionName;
    private String awardName;
    private LocalDate awardDate;
    private String members;
}
