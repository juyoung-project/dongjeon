import { useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CenteredAuthLayout } from "@/components/layout/CenteredAuthLayout";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Separator } from "@/components/ui/separator";
import { PasswordInput } from "@/features/auth/components/PasswordInput";
import { KakaoLoginButton } from "@/features/auth/components/KakaoLoginButton";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { signIn } from "@/features/auth/api";
import { isApiError } from "@/api/errors";
import { useAuthStore } from "@/store/useAuthStore";
import { takeAfterLogin } from "@/lib/afterLogin";
import { ROUTES } from "@/lib/constants";

const schema = z.object({
  email: z.string().email("올바른 이메일을 입력해주세요."),
  password: z.string().min(1, "비밀번호를 입력해주세요."),
});

type FormValues = z.infer<typeof schema>;

// 백엔드 소셜 로그인 핸들러가 ?error= 로 넘기는 값
const OAUTH_ERROR_MESSAGES: Record<string, string> = {
  suspended: "이용이 정지된 계정입니다.",
  oauth: "카카오 로그인에 실패했습니다. 다시 시도해주세요.",
};

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const setSession = useAuthStore((s) => s.setSession);
  const [serverError, setServerError] = useState<string | null>(null);
  const signupSuccess = Boolean(
    (location.state as { signupSuccess?: boolean } | null)?.signupSuccess,
  );
  const oauthErrorCode = searchParams.get("error");
  const oauthError = oauthErrorCode
    ? (OAUTH_ERROR_MESSAGES[oauthErrorCode] ?? OAUTH_ERROR_MESSAGES.oauth)
    : null;

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    setServerError(null);
    try {
      const res = await signIn(values);
      setSession(res);
      navigate(takeAfterLogin(), { replace: true });
    } catch (e) {
      setServerError(isApiError(e) ? e.message : "로그인에 실패했습니다.");
    }
  };

  const errorMessage = serverError ?? oauthError;

  return (
    <CenteredAuthLayout>
      <div className="space-y-6">
        <h2 className="text-2xl font-bold tracking-tight">로그인</h2>

        {signupSuccess && (
          <div className="rounded-lg bg-accent p-3 text-sm text-accent-foreground">
            회원가입이 완료되었습니다. 로그인해주세요.
          </div>
        )}
        {errorMessage && <ErrorAlert message={errorMessage} />}

        <KakaoLoginButton />

        <div className="flex items-center gap-3 text-xs text-muted-foreground">
          <Separator className="flex-1" />
          또는 이메일로 로그인
          <Separator className="flex-1" />
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
          <div className="space-y-2">
            <Label htmlFor="email">이메일</Label>
            <Input id="email" type="email" autoComplete="email" {...register("email")} />
            {errors.email && <p className="text-xs text-destructive">{errors.email.message}</p>}
          </div>
          <div className="space-y-2">
            <Label htmlFor="password">비밀번호</Label>
            <PasswordInput
              id="password"
              autoComplete="current-password"
              {...register("password")}
            />
            {errors.password && (
              <p className="text-xs text-destructive">{errors.password.message}</p>
            )}
          </div>
          <Button
            type="submit"
            disabled={isSubmitting}
            className="bg-brand text-foreground hover:bg-brand/85 w-full"
          >
            {isSubmitting ? "로그인 중..." : "로그인"}
          </Button>
        </form>

        <p className="text-center text-sm text-muted-foreground">
          계정이 없으신가요?{" "}
          <Link to={ROUTES.signup} className="font-medium text-primary hover:underline">
            회원가입
          </Link>
        </p>
      </div>
    </CenteredAuthLayout>
  );
}
