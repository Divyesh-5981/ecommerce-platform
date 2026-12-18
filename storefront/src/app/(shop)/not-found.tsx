import { SearchBox } from '@/features/catalog';
import { ProblemPage } from '@/shared/ui/problem-page';

export default function NotFound() {
  return (
    <ProblemPage title="We cannot find this page">
      <p>It may have moved, or the product is no longer sold. Perhaps a search helps.</p>
      <SearchBox />
    </ProblemPage>
  );
}
