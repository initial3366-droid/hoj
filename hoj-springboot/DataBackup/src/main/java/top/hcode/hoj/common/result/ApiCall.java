package top.hcode.hoj.common.result;

import top.hcode.hoj.common.exception.*;
import top.hcode.hoj.exception.AccessException;

import java.io.IOException;

/** Preserve the JSON business status contract. Authentication and runtime failures still reach MVC advice. */
public final class ApiCall {
    private ApiCall() {}

    @FunctionalInterface
    public interface Query<T> {
        CommonResult<T> get() throws StatusForbiddenException, AccessException, StatusAccessDeniedException,
                StatusNotFoundException, StatusFailException, StatusSystemErrorException, IOException;
    }

    @FunctionalInterface
    public interface Command {
        void run() throws StatusForbiddenException, AccessException, StatusAccessDeniedException,
                StatusNotFoundException, StatusFailException, StatusSystemErrorException, IOException;
    }

    public static CommonResult<Void> execute(Command command) {
        return invoke(() -> {
            command.run();
            return CommonResult.successResponse();
        });
    }

    public static <T> CommonResult<T> invoke(Query<T> query) {
        try {
            return query.get();
        } catch (StatusForbiddenException | AccessException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.FORBIDDEN);
        } catch (StatusAccessDeniedException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.ACCESS_DENIED);
        } catch (StatusNotFoundException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.NOT_FOUND);
        } catch (StatusSystemErrorException e) {
            return CommonResult.errorResponse(e.getMessage(), ResultStatus.SYSTEM_ERROR);
        } catch (StatusFailException | IOException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }
}
