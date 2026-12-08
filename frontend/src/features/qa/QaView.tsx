/** Hỏi đáp: published web articles for every signed-in reader. `onCreateTicket` exists only for customers. */
export function QaView({ onCreateTicket }: { onCreateTicket?: (subject: string) => void }) {
  return <main className="kb-view" aria-label="Hỏi đáp"><h1>Hỏi đáp</h1>
    {onCreateTicket && <button onClick={() => onCreateTicket('')}>Tạo yêu cầu hỗ trợ</button>}</main>;
}
