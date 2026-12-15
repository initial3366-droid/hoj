package top.hcode.hoj.service.admin.contest;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.mapper.ContestMapper;
import top.hcode.hoj.mapper.ContestRegisterMapper;
import top.hcode.hoj.mapper.UserInfoMapper;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestRegister;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.pojo.vo.ContestRosterMemberVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.validator.ContestValidator;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContestRosterService {

    private static final int MAX_NUMBERS = 5000;
    private final ContestMapper contestMapper;
    private final ContestRegisterMapper registerMapper;
    private final UserInfoMapper userMapper;
    private final ContestValidator contestValidator;

    @Transactional
    public CommonResult<ImportResult> importRoster(Long cid, String pasted, MultipartFile file) {
        Contest contest = contestMapper.selectById(cid);
        ResultStatus access = checkRosterAccess(contest);
        if (access != ResultStatus.SUCCESS) {
            return CommonResult.errorResponse(access);
        }

        List<String> inputs;
        try {
            inputs = readNumbers(pasted, file);
        } catch (IllegalArgumentException ex) {
            return CommonResult.errorResponse(ex.getMessage());
        }
        if (inputs.isEmpty() || inputs.size() > MAX_NUMBERS) {
            return CommonResult.errorResponse("请输入 1 至 5000 个学号");
        }

        Set<String> numbers = new LinkedHashSet<>(inputs);
        ImportResult result = new ImportResult();
        result.setDuplicate(inputs.size() - numbers.size());
        Map<String, List<UserInfo>> users = userMapper.selectList(Wrappers.<UserInfo>lambdaQuery()
                .select(UserInfo::getUuid, UserInfo::getUsername, UserInfo::getNumber, UserInfo::getStatus)
                .in(UserInfo::getNumber, numbers)).stream()
                .collect(Collectors.groupingBy(UserInfo::getNumber));

        Set<String> eligibleUsers = new LinkedHashSet<>();
        for (String number : numbers) {
            List<UserInfo> matches = users.getOrDefault(number, Collections.emptyList());
            if (matches.isEmpty()) {
                result.getUnmatched().add(number);
            } else if (matches.size() > 1) {
                result.getAmbiguous().add(number);
            } else {
                UserInfo user = matches.get(0);
                if (user.getStatus() != 0) {
                    result.getDisabled().add(number);
                } else if (Boolean.TRUE.equals(contest.getOpenAccountLimit())
                        && !contestValidator.validateAccountRule(contest.getAccountLimitRule(), user.getUsername())) {
                    result.getRestricted().add(number);
                } else {
                    eligibleUsers.add(user.getUuid());
                }
            }
        }

        if (!eligibleUsers.isEmpty()) {
            Set<String> registered = registerMapper.selectList(Wrappers.<ContestRegister>lambdaQuery()
                    .select(ContestRegister::getUid).eq(ContestRegister::getCid, cid)
                    .in(ContestRegister::getUid, eligibleUsers)).stream()
                    .map(ContestRegister::getUid).collect(Collectors.toSet());
            for (String uid : eligibleUsers) {
                if (registered.contains(uid)) {
                    result.alreadyRegistered++;
                    continue;
                }
                try {
                    registerMapper.insert(new ContestRegister().setCid(cid).setUid(uid).setStatus(0));
                    result.imported++;
                } catch (DuplicateKeyException concurrentRegistration) {
                    result.alreadyRegistered++;
                }
            }
        }
        return CommonResult.successResponse(result);
    }

    public CommonResult<IPage<ContestRosterMemberVO>> listRoster(Long cid, int currentPage, int limit) {
        ResultStatus access = checkRosterAccess(contestMapper.selectById(cid));
        if (access != ResultStatus.SUCCESS) {
            return CommonResult.errorResponse(access);
        }
        Page<ContestRosterMemberVO> page = new Page<>(Math.max(1, currentPage), Math.max(1, Math.min(50, limit)));
        return CommonResult.successResponse(registerMapper.listRoster(page, cid));
    }

    public CommonResult<Void> removeRegistration(Long cid, Long registrationId) {
        ResultStatus access = checkRosterAccess(contestMapper.selectById(cid));
        if (access != ResultStatus.SUCCESS) {
            return CommonResult.errorResponse(access);
        }
        registerMapper.delete(Wrappers.<ContestRegister>lambdaQuery()
                .eq(ContestRegister::getCid, cid).eq(ContestRegister::getId, registrationId));
        return CommonResult.successResponse();
    }

    private ResultStatus checkRosterAccess(Contest contest) {
        if (contest == null || Boolean.TRUE.equals(contest.getIsGroup())) {
            return ResultStatus.NOT_FOUND;
        }
        Subject subject = SecurityUtils.getSubject();
        AccountProfile operator = (AccountProfile) subject.getPrincipal();
        return subject.hasRole("root") || contest.getUid().equals(operator.getUid())
                ? ResultStatus.SUCCESS : ResultStatus.FORBIDDEN;
    }

    private List<String> readNumbers(String pasted, MultipartFile file) {
        String text = pasted == null ? "" : pasted.replace("\uFEFF", "").trim();
        if (file == null || file.isEmpty()) {
            return Arrays.stream(text.split("[\\s\\p{Z},，;；]+"))
                    .filter(value -> !value.isEmpty() && !isHeader(value))
                    .collect(Collectors.toList());
        }
        if (!text.isEmpty()) {
            throw new IllegalArgumentException("请选择粘贴学号或上传 Excel 中的一种方式");
        }
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("").toLowerCase(Locale.ROOT);
        if (!(name.endsWith(".xlsx") || name.endsWith(".xls")) || file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("请选择不超过 5 MB 的 .xlsx 或 .xls 文件");
        }
        List<String> values = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (InputStream input = file.getInputStream(); Workbook workbook = WorkbookFactory.create(input)) {
            for (Sheet sheet : workbook) {
                boolean first = true;
                for (Row row : sheet) {
                    for (Cell cell : row) {
                        if (cell.getColumnIndex() != 0 && !formatter.formatCellValue(cell).trim().isEmpty()) {
                            throw new IllegalArgumentException("Excel 只允许在第一列填写学号");
                        }
                    }
                    String value = readCell(row.getCell(0), formatter);
                    if (value.isEmpty()) {
                        continue;
                    }
                    if (!first || !isHeader(value)) {
                        values.add(value);
                    }
                    first = false;
                    if (values.size() > MAX_NUMBERS) {
                        throw new IllegalArgumentException("每次最多导入 5000 个学号");
                    }
                }
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException("无法读取 Excel，请检查文件格式");
        }
        return values;
    }

    private String readCell(Cell cell, DataFormatter formatter) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return "";
        }
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue().trim();
        }
        if (cell.getCellType() == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            BigDecimal number = BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros();
            if (number.signum() >= 0 && number.scale() <= 0 && number.precision() - number.scale() <= 15) {
                String formatted = formatter.formatCellValue(cell).trim();
                return formatted.matches("[0-9]+") ? formatted : number.toPlainString();
            }
        }
        throw new IllegalArgumentException("学号单元格必须是文本或不超过 15 位的整数，含前导零的学号请使用文本格式");
    }

    private boolean isHeader(String value) {
        return "学号".equals(value) || "學號".equals(value) || "student_number".equalsIgnoreCase(value);
    }

    @Data
    public static class ImportResult {
        private int imported;
        private int alreadyRegistered;
        private int duplicate;
        private final List<String> unmatched = new ArrayList<>();
        private final List<String> ambiguous = new ArrayList<>();
        private final List<String> disabled = new ArrayList<>();
        private final List<String> restricted = new ArrayList<>();
    }
}
