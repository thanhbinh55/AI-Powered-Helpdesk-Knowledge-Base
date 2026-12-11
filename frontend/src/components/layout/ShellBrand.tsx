export function ShellBrand({ compactAt }: { compactAt?: string }) {
  const assets = `${import.meta.env.BASE_URL}brand/`;
  return (
    <picture className="shell-brand">
      {compactAt && <source media={compactAt} srcSet={`${assets}clarune-compact-dark.svg`} />}
      <img src={`${assets}clarune-logo-dark.svg`} alt="Clarune" width={110} height={28} />
    </picture>
  );
}
