declare module '@toast-ui/react-editor' {
  import * as React from 'react'
  
  export interface EditorProps {
    initialEditType?: 'markdown' | 'wysiwyg'
    previewStyle?: 'tab' | 'vertical'
    height?: string
    initialValue?: string
    hideModeSwitch?: boolean
    toolbarItems?: string[][]
    plugins?: any[]
    events?: {
      load?: (editor: any) => void
    }
    onChange?: () => void
  }
  
  export interface EditorInstance {
    getInstance: () => {
      getMarkdown: () => string
      getHTML: () => string
      setMarkdown: (content: string) => void
      setReadOnly: (readOnly: boolean) => void
    }
  }
  
  export class Editor extends React.Component<EditorProps> {}
}


declare module '@toast-ui/editor-plugin-color-syntax' {
  const plugin: any
  export default plugin
}


