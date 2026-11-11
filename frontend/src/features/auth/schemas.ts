import { z } from "zod";

/** BR-20 / RegisterRequest phone. */
export const PHONE_PATTERN = /^(0|\+84)(3|5|7|8|9)[0-9]{8}$/;

/** D-028: 8–72 characters with at least one letter and one digit. */
const PASSWORD_POLICY = /^(?=.*\p{L})(?=.*\d).+$/u;

const emailField = z
  .string()
  .trim()
  .min(1, "validation.email")
  .max(254, "validation.email")
  .email("validation.email");

export const loginSchema = z.object({
  email: emailField,
  password: z.string().min(1, "validation.passwordRequired").max(72, "validation.password"),
});

export const registerSchema = z.object({
  email: emailField,
  password: z
    .string()
    .min(8, "validation.password")
    .max(72, "validation.password")
    .regex(PASSWORD_POLICY, "validation.password"),
  fullName: z.string().trim().min(2, "validation.fullName").max(100, "validation.fullName"),
  phone: z.string().trim().regex(PHONE_PATTERN, "validation.phone"),
});

export type LoginValues = z.infer<typeof loginSchema>;
export type RegisterValues = z.infer<typeof registerSchema>;
