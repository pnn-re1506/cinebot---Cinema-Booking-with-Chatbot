import type { ReactNode } from "react";
import { Link } from "react-router";

export type CatalogLinkProps = {
  href: string;
  className?: string;
  children: ReactNode;
  "aria-describedby"?: string;
  "aria-labelledby"?: string;
};

export function CatalogRouterLink({ href, className, children, ...rest }: CatalogLinkProps) {
  return (
    <Link to={href} className={className} {...rest}>
      {children}
    </Link>
  );
}
