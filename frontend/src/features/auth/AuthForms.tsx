import { zodResolver } from "@hookform/resolvers/zod";
import { useId, useState } from "react";
import { useForm, type FieldPath, type UseFormSetError } from "react-hook-form";
import { useTranslation } from "react-i18next";
import { Button } from "@/components/ui/button";
import { Form, FormField } from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { type AuthFieldName, type AuthUser, toAuthUser } from "./model";
import { mapAuthError } from "./problems";
import { loginSchema, registerSchema, type LoginValues, type RegisterValues } from "./schemas";
import { login, register } from "./session";

const inputClass = "font-body min-h-11";

function AuthField({
  name,
  label,
  type,
  autoComplete,
}: {
  name: AuthFieldName;
  label: string;
  type: "email" | "password" | "text" | "tel";
  autoComplete: string;
}) {
  const { t } = useTranslation("auth");
  const id = useId();
  const errorId = `${id}-error`;

  return (
    <FormField
      name={name}
      render={({ field, fieldState }) => {
        const message = fieldState.error?.message ? t(fieldState.error.message) : null;
        return (
          <div className="grid gap-2">
            <Label htmlFor={id} className="font-label">
              {label}
            </Label>
            <Input
              name={field.name}
              value={field.value}
              onChange={field.onChange}
              onBlur={field.onBlur}
              id={id}
              type={type}
              autoComplete={autoComplete}
              spellCheck={type === "email" || type === "password" ? false : undefined}
              inputMode={type === "tel" ? "tel" : undefined}
              aria-required="true"
              aria-invalid={message ? true : undefined}
              aria-describedby={message ? errorId : undefined}
              className={inputClass}
            />
            {message ? (
              <p id={errorId} className="text-destructive font-body text-sm">
                {message}
              </p>
            ) : null}
          </div>
        );
      }}
    />
  );
}

function applyFieldErrors<T extends LoginValues | RegisterValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  setFormError: (error: { key: string; values?: { seconds: number } } | null) => void,
): void {
  const mapped = mapAuthError(error);
  const fields = Object.entries(mapped.fields) as Array<[AuthFieldName, string]>;
  for (const [field, key] of fields) {
    setError(field as FieldPath<T>, { message: key });
  }
  if (mapped.formKey) {
    setFormError({ key: mapped.formKey, values: mapped.formValues });
  }
}

export function LoginForm({
  idPrefix,
  onAuthenticated,
}: {
  idPrefix: string;
  onAuthenticated: (user: AuthUser) => void;
}) {
  const { t } = useTranslation("auth");
  const formErrorId = useId();
  const [formError, setFormError] = useState<{ key: string; values?: { seconds: number } } | null>(null);
  const form = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  async function onSubmit(values: LoginValues): Promise<void> {
    setFormError(null);
    try {
      const profile = await login(values);
      onAuthenticated(toAuthUser(profile));
    } catch (error) {
      applyFieldErrors(error, form.setError, setFormError);
    }
  }

  return (
    <Form {...form}>
      <form
        id={idPrefix}
        noValidate
        className="grid gap-4"
        aria-describedby={formError ? formErrorId : undefined}
        onSubmit={(event) => {
          void form.handleSubmit(onSubmit)(event);
        }}
      >
        {formError ? (
          <p id={formErrorId} role="alert" className="text-destructive font-body text-sm">
            {t(formError.key, formError.values)}
          </p>
        ) : null}
        <AuthField name="email" label={t("fields.email")} type="email" autoComplete="email" />
        <AuthField name="password" label={t("fields.password")} type="password" autoComplete="current-password" />
        <Button
          type="submit"
          className="font-display-action min-h-11 w-full"
          disabled={form.formState.isSubmitting}
          aria-busy={form.formState.isSubmitting}
        >
          {form.formState.isSubmitting ? t("login.submitting") : t("login.submit")}
        </Button>
      </form>
    </Form>
  );
}

export function RegisterForm({
  idPrefix,
  onAuthenticated,
}: {
  idPrefix: string;
  onAuthenticated: (user: AuthUser) => void;
}) {
  const { t } = useTranslation("auth");
  const formErrorId = useId();
  const [formError, setFormError] = useState<{ key: string; values?: { seconds: number } } | null>(null);
  const form = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { email: "", password: "", fullName: "", phone: "" },
  });

  async function onSubmit(values: RegisterValues): Promise<void> {
    setFormError(null);
    try {
      const profile = await register(values);
      onAuthenticated(toAuthUser(profile));
    } catch (error) {
      applyFieldErrors(error, form.setError, setFormError);
    }
  }

  return (
    <Form {...form}>
      <form
        id={idPrefix}
        noValidate
        className="grid gap-4"
        aria-describedby={formError ? formErrorId : undefined}
        onSubmit={(event) => {
          void form.handleSubmit(onSubmit)(event);
        }}
      >
        {formError ? (
          <p id={formErrorId} role="alert" className="text-destructive font-body text-sm">
            {t(formError.key, formError.values)}
          </p>
        ) : null}
        <AuthField name="fullName" label={t("fields.fullName")} type="text" autoComplete="name" />
        <AuthField name="email" label={t("fields.email")} type="email" autoComplete="email" />
        <AuthField name="phone" label={t("fields.phone")} type="tel" autoComplete="tel" />
        <AuthField name="password" label={t("fields.password")} type="password" autoComplete="new-password" />
        <Button
          type="submit"
          className="font-display-action min-h-11 w-full"
          disabled={form.formState.isSubmitting}
          aria-busy={form.formState.isSubmitting}
        >
          {form.formState.isSubmitting ? t("register.submitting") : t("register.submit")}
        </Button>
      </form>
    </Form>
  );
}
