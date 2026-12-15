package top.hcode.hoj.submission;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import top.hcode.hoj.pojo.entity.contest.Contest;

import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

@Component
@RequiredArgsConstructor
public class RankRevision {
    private final JdbcTemplate db;
    @Value("${hoj.durable.enabled:false}")
    private boolean enabled;

    public void bump(long cid) {
        if (enabled && cid > 0) {
            db.update("INSERT INTO contest_rank_revision(cid,revision) VALUES(?,1) ON DUPLICATE KEY UPDATE revision=revision+1",cid);
        }
    }

    public String key(String type, Contest contest, boolean sealed, boolean after, List<Integer> external) {
        TreeSet<Long> ids = new TreeSet<>();
        if (external != null) external.forEach(id -> ids.add(id.longValue()));
        StringBuilder key = new StringBuilder("rank:v2:").append(type).append(':').append(contest.getId())
                .append(':').append(sealed).append(':').append(after).append(':').append(contest.getOiRankScoreType())
                .append(':').append(contest.getSealRankTime()==null ? 0 : contest.getSealRankTime().getTime())
                .append(':').append(ids);
        ids.add(contest.getId());
        if (enabled) {
            String marks = String.join(",", Collections.nCopies(ids.size(), "?"));
            List<String> revisions = db.queryForList("SELECT CONCAT(cid, '=', revision) FROM contest_rank_revision " +
                    "WHERE cid IN (" + marks + ") ORDER BY cid", String.class, ids.toArray());
            key.append(':').append(revisions);
        }
        return key.toString();
    }
}
