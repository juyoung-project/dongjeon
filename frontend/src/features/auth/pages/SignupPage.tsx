import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CenteredAuthLayout } from "@/components/layout/CenteredAuthLayout";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { PasswordInput } from "@/features/auth/components/PasswordInput";
import { ErrorAlert } from "@/components/common/ErrorAlert";
import { signUp } from "@/features/auth/api";
import { isApiError } from "@/api/errors";
import { ROUTES } from "@/lib/constants";

const schema = z
  .object({
    // 길이 제한은 서버 규칙(SignUpRequest)과 같다.
    name: z.string().min(1, "이름을 입력해주세요.").max(10, "이름은 10자 이하여야 합니다."),
    email: z
      .string()
      .email("올바른 이메일을 입력해주세요.")
      .max(50, "이메일은 50자 이하여야 합니다."),
    // 서버 규칙(SignUpRequest)과 같다: 8~64자, 영문과 숫자 포함
    password: z
      .string()
      .min(8, "비밀번호는 8자 이상이어야 합니다.")
      .max(64, "비밀번호는 64자 이하여야 합니다.")
      .regex(/^(?=.*[A-Za-z])(?=.*\d).+$/, "비밀번호는 영문과 숫자를 모두 포함해야 합니다."),
    passwordConfirm: z.string().min(1, "비밀번호를 다시 입력해주세요."),
  })
  .refine((values) => values.password === values.passwordConfirm, {
    message: "비밀번호가 일치하지 않습니다.",
    path: ["passwordConfirm"],
  });

type FormValues = z.infer<typeof schema>;

export function SignupPage() {
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);
  const [emailError, setEmailError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    setServerError(null);
    setEmailError(null);
    try {
      await signUp({ email: values.email, password: values.password, name: values.name });
      navigate(ROUTES.login, { replace: true, state: { signupSuccess: true } });
    } catch (e) {
      if (isApiError(e) && e.code === "E409") {
        setEmailError("이미 사용 중인 이메일입니다.");
      } else {
        setServerError(isApiError(e) ? e.message : "회원가입에 실패했습니다.");
      }
    }
  };

  return (
    <CenteredAuthLayout>
      <div className="space-y-6">
        <h2 className="text-2xl font-bold tracking-tight">회원가입</h2>

        {serverError && <ErrorAlert message={serverError} />}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
          <div className="space-y-2">
            <Label htmlFor="name">이름</Label>
            <Input id="name" autoComplete="name" {...register("name")} />
            {errors.name && <p className="text-xs text-destructive">{errors.name.message}</p>}
          </div>
          <div className="space-y-2">
            <Label htmlFor="email">이메일</Label>
            <Input id="email" type="email" autoComplete="email" {...register("email")} />
            {(errors.email || emailError) && (
              <p className="text-xs text-destructive">{errors.email?.message ?? emailError}</p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="password">비밀번호</Label>
            <PasswordInput id="password" autoComplete="new-password" {...register("password")} />
            {!errors.password && (
              <p className="text-xs text-muted-foreground">8자 이상, 영문과 숫자를 섞어주세요.</p>
            )}
            {errors.password && (
              <p className="text-xs text-destructive">{errors.password.message}</p>
            )}
          </div>
          <div className="space-y-2">
            <Label htmlFor="password-confirm">비밀번호 확인</Label>
            <PasswordInput
              id="password-confirm"
              autoComplete="new-password"
              {...register("passwordConfirm")}
            />
            {errors.passwordConfirm && (
              <p className="text-xs text-destructive">{errors.passwordConfirm.message}</p>
            )}
          </div>
          <Button
            type="submit"
            disabled={isSubmitting}
            className="bg-brand text-foreground hover:bg-brand/85 w-full"
          >
            {isSubmitting ? "가입 중..." : "회원가입"}
          </Button>
        </form>

        <p className="text-center text-sm text-muted-foreground">
          이미 계정이 있으신가요?{" "}
          <Link to={ROUTES.login} className="font-medium text-primary hover:underline">
            로그인
          </Link>
        </p>
      </div>
    </CenteredAuthLayout>
  );
}
