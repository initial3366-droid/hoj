package top.hcode.hoj.pojo.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class HeuristicScoreVO {
    private Long position;
    private String username;
    private String uid;
    private String avatar;
    private String school;
    private Integer status;
    private Integer time;
    private Integer memory;
    private Integer length;
    private BigDecimal score;
    private Long attempts;
    private String problemId;
    private Long submitId;
    private Date submitTime;
    private String language;
}
