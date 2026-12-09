import Icon from './Icon.jsx'

export default function AiBadge({ ai }) {
  return ai
    ? <span className="ai-badge" title="Written by Claude from EduNest data"><Icon name="sparkles" size={12} strokeWidth={2.2} />AI</span>
    : <span className="ai-badge offline" title="AI is not configured, so a rule-based answer is shown">Basic</span>
}
