import { PageHeader } from '../components/ui';

/** Phone numbers for India. Another country needs other numbers here. */
export default function HelpPage() {
  return (
    <div className="max-w-2xl">
      <PageHeader title="Get help" description="You do not need to wait until it gets worse. Talking early is a good reason to call." />
      <ul className="space-y-4">
        <li className="panel p-5">
          <h2 className="text-lg font-semibold">In danger right now</h2>
          <p className="mt-1">Call <a href="tel:112" className="link text-lg">112</a>, or go to the nearest hospital. If you can, do not stay alone.</p>
        </li>
        <li className="panel p-5">
          <h2 className="text-lg font-semibold">Tele-MANAS</h2>
          <p className="mt-1">Call <a href="tel:14416" className="link text-lg">14416</a>. Free mental health support from the Government of India, day and night, in many languages.</p>
        </li>
        <li className="panel p-5">
          <h2 className="text-lg font-semibold">At your college</h2>
          <p className="mt-1">Your counselling centre, a mentor or a teacher you trust. They can also help with deadlines.</p>
        </li>
        <li className="panel p-5">
          <h2 className="text-lg font-semibold">Outside India</h2>
          <p className="mt-1"><a href="https://findahelpline.com" className="link" target="_blank" rel="noreferrer">findahelpline.com</a> lists free helplines by country.</p>
        </li>
      </ul>
      <p className="mt-6 text-sm text-muted">CalmCampus AI is a student project for planning and self-reflection. It cannot diagnose or treat anything, and no counsellor watches your check-ins.</p>
    </div>
  );
}
