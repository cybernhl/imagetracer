import UIKit
import SwiftUI
import Common

struct ComposeView: UIViewControllerRepresentable {
    var onSelectImage: () -> Void
    var lastSelectedImage: ImageData?

    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onSelectImage: onSelectImage, lastSelectedImage: lastSelectedImage)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {
        // In a real app, we might need a more sophisticated way to update the state
        // but for KMP integration this often requires Recomposition on the Kotlin side
    }
}

struct ContentView: View {
    @State private var showImagePicker = false
    @State private var selectedImageData: ImageData? = nil

    var body: some View {
        ComposeView(
            onSelectImage: { showImagePicker = true },
            lastSelectedImage: selectedImageData
        )
        .ignoresSafeArea()
        .sheet(isPresented: $showImagePicker) {
            ImagePicker(selectedImageData: $selectedImageData)
        }
    }
}

struct ImagePicker: UIViewControllerRepresentable {
    @Binding var selectedImageData: ImageData?

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(self)
    }

    class Coordinator: NSObject, UINavigationControllerDelegate, UIImagePickerControllerDelegate {
        let parent: ImagePicker

        init(_ parent: ImagePicker) {
            self.parent = parent
        }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey : Any]) {
            if let image = info[.originalImage] as? UIImage {
                // Call our Kotlin extension
                parent.selectedImageData = ImageDataUtilsKt.toImageData(image)
            }
            picker.dismiss(animated: true)
        }
    }
}
