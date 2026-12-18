import { ProblemPage } from '@/shared/ui/problem-page';

/** For addresses outside the shop pages, which have no header. */
export default function NotFound() {
  return (
    <ProblemPage title="We cannot find this page">
      <p>It may have moved.</p>
    </ProblemPage>
  );
}
